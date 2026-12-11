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

Uygulama bu değerleri `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` ve
`SPRING_DATASOURCE_PASSWORD` olarak alır (compose dosyası bunları ayarlar).

## 4. Docker İmajı
`Dockerfile` iki aşamalıdır:
1. **build:** Maven imajında bağımlılıklar indirilir (ayrı katman) ve jar derlenir.
2. **runtime:** Yalnızca JRE içeren hafif imajda, root olmayan kullanıcıyla jar çalıştırılır.

Konteyner sağlık kontrolü `/login` sayfasını sorgular. PostgreSQL hazır olana kadar uygulama başlamaz
(`depends_on` + `pg_isready` kontrolü).

## 5. Veritabanı
- Şema, Hibernate tarafından otomatik güncellenir (`spring.jpa.hibernate.ddl-auto=update`).
- `src/main/resources/data.sql` örnek kullanıcıları içerir, ancak `application.properties` içinde
  `spring.sql.init.mode=always` ayarı yoktur. Spring Boot varsayılan olarak bu dosyayı yalnızca gömülü
  veritabanlarında (H2 gibi) çalıştırır, yani PostgreSQL'de büyük ihtimalle yüklenmez. İlk kullanıcıları
  `/register` sayfasından oluşturabilirsiniz. Ayrıca `data.sql` içindeki yorum şifrenin `password123`
  olduğunu söylese de BCrypt hash'i bu şifreyle eşleşmiyor, bu yüzden örnek kullanıcılarla
  `password123` kullanılarak giriş yapılamaz (SRS bölüm 7, madde 7).
- Veriler `pgdata` Docker volume'unda saklanır. Sıfırlamak için:
  ```bash
  docker compose down -v
  ```
- Sürümlü migration aracı henüz yoktur (Planlanan: Hafta 4).

## 6. Yerelde Çalıştırma (Docker olmadan)
PostgreSQL'in `localhost:5432` üzerinde, `application.properties` içindeki bilgilerle çalışması gerekir:

```bash
mvn spring-boot:run
```

Testler H2 veritabanı ile çalışır:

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
| Giriş yapılamıyor | Veritabanı boş, hiç kullanıcı yok | `/register` sayfasından kullanıcı oluşturun, `docker compose logs app` ile hatalara bakın |

## 9. Güvenlik Notları
- Varsayılan şifreler ve `data.sql` içindeki örnek kullanıcılar yalnızca geliştirme içindir.
- `/register` sayfası şu an kullanıcının kendi rolünü seçmesine izin veriyor (SRS bölüm 7, madde 5).
- `.env` dosyasını asla commit'lemeyin (`.gitignore`'da tanımlıdır).
