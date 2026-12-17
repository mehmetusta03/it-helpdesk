# Deployment Rehberi (Başlangıç Taslağı)

Bu doküman uygulamanın Docker ile nasıl çalıştırılacağını anlatır. Final sürüm Hafta 6'da
tamamlanacaktır (Jira: "Deployment rehberi").

## 1. Gereksinimler
- Docker ve Docker Compose (Docker Desktop veya Linux'ta Docker Engine + Compose eklentisi)
- Boş portlar: **8080** (uygulama) ve **5432** (PostgreSQL)

## 2. Hızlı Başlangıç

```bash
git clone https://github.com/mehmetusta03/it-helpdesk.git
cd it-helpdesk

# (İsteğe bağlı) kendi şifrelerinizi ayarlayın
cp .env.example .env
# .env dosyasını düzenleyin

docker compose up --build
```

Uygulama `http://localhost:8080` adresinde açılır. İlk build, bağımlılıkları indirdiği için birkaç
dakika sürebilir; sonraki build'ler Docker katman önbelleği sayesinde daha hızlıdır.

`.env` oluşturmazsanız `docker-compose.yml` içindeki varsayılan (geliştirme) değerler kullanılır.

## 3. Ortam Değişkenleri

| Değişken | Varsayılan | Açıklama |
|---|---|---|
| `POSTGRES_DB` | `ithelpdesk` | Veritabanı adı |
| `POSTGRES_USER` | `helpdesk_user` | Veritabanı kullanıcısı |
| `POSTGRES_PASSWORD` | `helpdesk_pass` | Veritabanı şifresi (**üretimde mutlaka değiştirin**) |
| `FLYWAY_LOCATIONS` | `classpath:db/migration,classpath:db/seed` | Flyway migration klasörleri. Demo kullanıcılarını kapatmak için `classpath:db/migration` |

Uygulama bu değerleri `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` ve
`SPRING_DATASOURCE_PASSWORD` olarak alır (compose dosyası bunları ayarlar).

## 4. Docker İmajı
`Dockerfile` iki aşamalıdır:
1. **build:** Maven imajında bağımlılıklar indirilir (ayrı katman) ve jar derlenir.
2. **runtime:** Yalnızca JRE içeren hafif imajda, root olmayan kullanıcıyla jar çalıştırılır.

Konteyner sağlık kontrolü `/login` sayfasını sorgular. PostgreSQL hazır olana kadar uygulama başlamaz
(`depends_on` + `pg_isready` kontrolü).

## 5. Veritabanı ve Migration'lar (Flyway)

Şema **Flyway** ile sürümlü migration'lar üzerinden yönetilir. Uygulama her açılışta bekleyen
migration'ları sırayla uygular, ardından Hibernate entity'lerin şemayla uyumlu olduğunu doğrular
(`spring.jpa.hibernate.ddl-auto=validate`). Hibernate artık şemayı kendisi değiştirmez; uyumsuzluk varsa
uygulama açılmaz ve hatayı loglar.

### Klasörler

| Klasör | İçerik | Ne zaman çalışır |
|---|---|---|
| `src/main/resources/db/migration` | Şema migration'ları (`V1__baseline_schema.sql`, ...) | Her ortamda (testler dahil) |
| `src/main/resources/db/seed` | Demo kullanıcıları (`V1_1__seed_demo_users.sql`) | Yalnızca `FLYWAY_LOCATIONS` bu klasörü içerdiğinde |

Uygulanan migration'lar veritabanındaki `flyway_schema_history` tablosunda tutulur:

```bash
docker compose exec db psql -U helpdesk_user -d ithelpdesk \
  -c "select version, description, success from flyway_schema_history order by installed_rank"
```

### Demo kullanıcıları
Varsayılan ayarda (`FLYWAY_LOCATIONS=classpath:db/migration,classpath:db/seed`) şu kullanıcılar eklenir,
hepsinin şifresi **`password123`**'tür:

| Kullanıcı adı | Rol |
|---|---|
| `ahmet.yilmaz` | EMPLOYEE |
| `elif.demir` | TECHNICIAN |
| `can.ozturk` | TECHNICIAN |
| `zeynep.kaya` | MANAGER |

Eski `data.sql` kaldırıldı: PostgreSQL'de hiç çalışmıyordu ve içindeki BCrypt hash'i `password123` ile
eşleşmiyordu. Yeni seed dosyasındaki hash doğrulanmıştır. Aynı kullanıcı adı zaten varsa satır atlanır.

Üretimde demo kullanıcılarını **kapatın**: `.env` dosyasına `FLYWAY_LOCATIONS=classpath:db/migration` yazın.

### Mevcut (Flyway öncesi) veritabanları
Flyway'den önce `ddl-auto=update` ile oluşturulmuş bir veritabanında tablolar zaten vardır.
`spring.flyway.baseline-on-migrate=true` ve `baseline-version=1` sayesinde Flyway bu veritabanını
V1 olarak işaretler, V1'i atlar ve sonraki migration'lardan (ör. demo kullanıcıları) devam eder.
Veri kaybı olmaz; ek bir işlem gerekmez. Temiz başlamak isterseniz `docker compose down -v` kullanın.

### Yeni migration ekleme (takım kuralı)
1. Entity'de değişiklik yaptığınızda (yeni alan, yeni tablo, yeni enum değeri) **aynı commit'te**
   `db/migration` altına yeni bir dosya ekleyin: `V2__add_xxx_column.sql`, `V3__...` şeklinde artan sürümle.
2. **Uygulanmış bir migration dosyasını asla değiştirmeyin**: Flyway checksum hatası verir ve uygulama açılmaz.
   Düzeltme gerekiyorsa yeni bir migration yazın.
3. SQL'i hem PostgreSQL hem H2'de çalışacak şekilde yazın (testler H2 üzerinde aynı migration'ları çalıştırır).
   `mvn -B clean verify` geçiyorsa migration H2'de doğrulanmış demektir.
4. Enum sütunlarında `CHECK` kısıtı vardır (ör. `users_role_check`). Bir enum'a yeni değer eklerseniz
   kısıtı da güncelleyin:
   ```sql
   ALTER TABLE service_requests DROP CONSTRAINT service_requests_status_check;
   ALTER TABLE service_requests ADD CONSTRAINT service_requests_status_check
       CHECK (status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'REOPENED', 'YENI_DEGER'));
   ```

### Verileri sıfırlama
Veriler `pgdata` Docker volume'unda saklanır. Sıfırlamak için:
```bash
docker compose down -v
```
Sonraki açılışta Flyway şemayı ve demo kullanıcılarını baştan oluşturur.

## 6. Yerelde Çalıştırma (Docker olmadan)
PostgreSQL'in `localhost:5432` üzerinde, `application.properties` içindeki bilgilerle çalışması gerekir:

```bash
mvn spring-boot:run
```

Testler H2 veritabanı ile çalışır. Test profili şemayı aynı Flyway migration'larıyla kurar
(demo kullanıcıları hariç), böylece her test çalışması migration'ları da doğrular:

```bash
mvn -B clean verify
```

## 7. CI
GitHub Actions (`.github/workflows/ci.yml`), `main` ve `develop` branch'lerine yapılan her push'ta ve
`main`'e açılan her PR'da JDK 17 ile `mvn -B clean verify` çalıştırır ve JaCoCo raporunu artifact olarak yükler.

## 8. Sorun Giderme

| Belirti | Olası neden | Çözüm |
|---|---|---|
| `port is already allocated` | 8080 veya 5432 başka bir süreçte kullanılıyor | O süreci durdurun veya `docker-compose.yml` içindeki port eşleşmesini değiştirin |
| Uygulama db'ye bağlanamıyor | Eski volume farklı şifreyle oluşturulmuş | `docker compose down -v` ile volume'u silip yeniden başlatın |
| Build sırasında bağımlılık indirilemiyor | İnternet / proxy sorunu | Bağlantıyı kontrol edip `docker compose build --no-cache` deneyin |
| Giriş yapılamıyor | Veritabanı boş, hiç kullanıcı yok | Demo kullanıcılarıyla (`password123`) deneyin veya `/register` sayfasından kullanıcı oluşturun, `docker compose logs app` ile hatalara bakın |
| `Schema-validation: missing column/table` | Entity değişti ama migration eklenmedi | `db/migration` altına yeni `V<n>__...sql` ekleyin (bölüm 5) |
| `Validate failed: Migration checksum mismatch` | Uygulanmış bir migration dosyası değiştirilmiş | Dosyayı eski haline getirin, değişikliği yeni bir migration olarak yazın |
| Logda `Flyway upgrade recommended: PostgreSQL 16 ...` uyarısı | Spring Boot 3.2'nin Flyway sürümü (9.22) PG16'yı resmi olarak listelemiyor | Yalnızca uyarıdır; PostgreSQL 16 üzerinde test edildi ve çalışıyor |

## 9. Güvenlik Notları
- Varsayılan şifreler ve demo kullanıcıları (`db/seed`, şifre `password123`) yalnızca geliştirme içindir.
  Üretimde `FLYWAY_LOCATIONS=classpath:db/migration` ile kapatın.
- `/register` sayfası şu an kullanıcının kendi rolünü seçmesine izin veriyor (SRS bölüm 7, madde 5).
- `.env` dosyasını asla commit'lemeyin (`.gitignore`'da tanımlıdır).
