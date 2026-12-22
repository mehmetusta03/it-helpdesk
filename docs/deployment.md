# Deployment Rehberi (Başlangıç Taslağı)

Bu doküman uygulamanın Docker ile nasıl çalıştırılacağını anlatır. Final sürüm Hafta 6'da
tamamlanacaktır (Jira: "Deployment rehberi").

## 1. Gereksinimler
- Docker ve Docker Compose **v2.24 veya üstü** (Docker Desktop veya Linux'ta Docker Engine + Compose eklentisi).
  Sürümü `docker compose version` ile kontrol edin.
- Boş portlar: **8080** (uygulama) ve geliştirme ortamında **5432** (PostgreSQL).
  Üretim ayarlarında (bölüm 3) PostgreSQL portu dışarı açılmaz.
- Deploy script'i için: Linux/macOS'ta `bash`, Windows'ta PowerShell 5.1+ (Windows ile birlikte gelir) ve `git`.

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

Bu komut **geliştirme** içindir: demo kullanıcıları yüklenir ve PostgreSQL portu dışarı açılır.
Sunucuya kurulum için bölüm 3'teki deploy script'ini kullanın.

## 3. Üretim Deployment'ı (otomatik script)

Üretim kurulumu tek komutla yapılır. Script en son kodu çeker, imajı derler, konteynerleri üretim
ayarlarıyla başlatır ve uygulama sağlıklı (healthy) olana kadar bekler.

```bash
# İlk kurulumda bir kez:
cp .env.example .env              # Windows: Copy-Item .env.example .env
# .env içinde en az POSTGRES_PASSWORD'ü güçlü bir şifreyle değiştirin.

# Linux / macOS / Git Bash
./scripts/deploy.sh

# Windows (PowerShell)
.\scripts\deploy.ps1
```

Sonraki her güncellemede aynı komutu tekrar çalıştırmanız yeterlidir. Veriler `pgdata` volume'unda
kaldığı için silinmez; yeni migration'lar uygulama açılırken otomatik uygulanır.

### Script'in adımları
1. **Ön kontroller:** `docker`, `docker compose` ve Docker servisinin çalıştığı; `.env` dosyasının var olduğu
   ve `POSTGRES_PASSWORD`'ün boş ya da varsayılan değerde (`change-me`, `helpdesk_pass`) olmadığı kontrol edilir.
2. **`git pull --ff-only`:** En son kod çekilir. Yerel değişiklik veya ayrışmış geçmiş varsa script durur
   (sunucudaki kodu sessizce birleştirmez).
3. **Build:** `docker compose build`
4. **Başlatma:** `docker compose up -d --remove-orphans --wait`. Konteynerler arka planda başlar, script
   hem veritabanının hem uygulamanın sağlık kontrolünü bekler.
5. **Sonuç:** Başarılıysa konteyner durumu ve adres yazdırılır, eski etiketsiz imajlar temizlenir
   (`docker image prune -f`). Süre dolarsa uygulamanın son 100 log satırı gösterilir ve script
   **1 hata koduyla** çıkar (CI veya başka bir script'ten çağrıldığında hata yakalanabilir).

### Seçenekler

| Bash (`deploy.sh`) | PowerShell (`deploy.ps1`) | Açıklama |
|---|---|---|
| `--skip-pull` | `-SkipPull` | `git pull` yapmadan mevcut kodla deploy eder |
| `--timeout 300` | `-Timeout 300` | Sağlık kontrolü için en fazla bekleme süresi (saniye, varsayılan 180). Bash'te `DEPLOY_TIMEOUT` ortam değişkeni de kullanılabilir |
| `--dev` | `-Dev` | `docker-compose.prod.yml` olmadan, geliştirme ayarlarıyla çalıştırır |
| `--help` | `Get-Help .\scripts\deploy.ps1` | Kullanım bilgisini gösterir |

Windows'ta `running scripts is disabled on this system` hatası alırsanız:
`powershell -ExecutionPolicy Bypass -File .\scripts\deploy.ps1`

### Üretim ayarları (`docker-compose.prod.yml`)
Script, `docker-compose.yml`'nin üzerine `docker-compose.prod.yml` dosyasını uygular. Elle çalıştırmak isterseniz:

```bash
docker compose -f docker-compose.yml -f docker-compose.prod.yml up -d --build --wait
```

| Ayar | Geliştirme (`docker-compose.yml`) | Üretim (`+ docker-compose.prod.yml`) |
|---|---|---|
| PostgreSQL portu | `5432` dışarı açık | Açık değil; yalnızca uygulama konteyneri erişir |
| `POSTGRES_PASSWORD` | Yoksa `helpdesk_pass` | **Zorunlu**; `.env`'de yoksa compose başlamaz |
| Demo kullanıcıları (`db/seed`) | Yüklenir | **Yüklenmez** (`FLYWAY_LOCATIONS=classpath:db/migration`, `.env`'deki değer dikkate alınmaz) |
| Yeniden başlatma | Yok | `restart: unless-stopped` (çökme veya sunucu yeniden başlatmasından sonra otomatik açılır) |
| Uygulama portu | `8080` | `APP_PORT` (varsayılan `8080`) |
| Thymeleaf şablon önbelleği | Kapalı | Açık |
| Swagger UI / OpenAPI dokümanı | Açık (giriş ister) | Kapalı |
| Log boyutu | Sınırsız | Konteyner başına en fazla 3 x 10 MB |

Üretimde demo kullanıcıları olmadığı için ilk kullanıcıyı `/register` sayfasından oluşturun.

## 4. Ortam Değişkenleri

Tüm değişkenler `.env` dosyasından okunur (örnek: `.env.example`).

| Değişken | Varsayılan | Açıklama |
|---|---|---|
| `POSTGRES_DB` | `ithelpdesk` | Veritabanı adı |
| `POSTGRES_USER` | `helpdesk_user` | Veritabanı kullanıcısı |
| `POSTGRES_PASSWORD` | `helpdesk_pass` | Veritabanı şifresi (**üretimde mutlaka değiştirin**) |
| `FLYWAY_LOCATIONS` | `classpath:db/migration,classpath:db/seed` | Flyway migration klasörleri. Demo kullanıcılarını kapatmak için `classpath:db/migration`. Üretim ayarlarında her zaman `classpath:db/migration` |
| `API_DOCS_ENABLED` | `true` | Swagger UI (`/swagger-ui.html`) ve OpenAPI dokümanı (`/v3/api-docs`). Üretim ayarlarında her zaman `false` |
| `LOG_LEVEL` | `INFO` | Uygulama log seviyesi (`DEBUG`, `INFO`, `WARN`, `ERROR`) |
| `COMPOSE_PROFILES` | (boş) | `monitoring` olunca Prometheus ve Grafana da başlar (bölüm 11) |
| `GRAFANA_ADMIN_PASSWORD` | `admin` | Grafana `admin` kullanıcısının ilk şifresi |
| `APP_PORT` | `8080` | Yalnızca üretim ayarlarında: uygulamanın sunucuda yayınlanacağı port |

### E-posta bildirimleri (isteğe bağlı)
E-posta gönderimi varsayılan olarak kapalıdır. Açmak için `.env` dosyasında aşağıdakileri ayarlayıp
deploy script'ini tekrar çalıştırın (ayrıntılar: `README.md` > "E-posta bildirimleri").

| Değişken | Varsayılan | Açıklama |
|---|---|---|
| `HELPDESK_MAIL_ENABLED` | `false` | `true` olunca bildirimler e-postayla da gönderilir |
| `HELPDESK_MAIL_FROM` | (boş) | Gönderici adresi. `HELPDESK_MAIL_ENABLED=true` iken **zorunludur**, boşsa uygulama açılmaz |
| `SPRING_MAIL_HOST` | `localhost` | SMTP sunucusu |
| `SPRING_MAIL_PORT` | `587` | SMTP portu |
| `SPRING_MAIL_USERNAME` | (boş) | SMTP kullanıcı adı |
| `SPRING_MAIL_PASSWORD` | (boş) | SMTP şifresi / uygulama şifresi (**`.env` dışında hiçbir yere yazmayın**) |
| `SMTP_AUTH` | `true` | SMTP kimlik doğrulaması |
| `SMTP_STARTTLS` | `true` | STARTTLS'i açar ve zorunlu kılar. Şifreleme kullanmayan bir test sunucusu için `false` |

SMTP bağlantı, okuma ve yazma zaman aşımları 5 saniyedir (`application.properties`). SMTP hatası
uygulamayı durdurmaz; uygulama içi bildirim yine oluşturulur.

Uygulama bu değerleri `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME` ve
`SPRING_DATASOURCE_PASSWORD` olarak alır (compose dosyası bunları ayarlar).

## 5. Docker İmajı
`Dockerfile` iki aşamalıdır:
1. **build:** Maven imajında bağımlılıklar indirilir (ayrı katman) ve jar derlenir.
2. **runtime:** Yalnızca JRE içeren hafif imajda, root olmayan kullanıcıyla jar çalıştırılır.

Konteyner sağlık kontrolü `http://localhost:8081/actuator/health/readiness` adresini sorgular (hem `Dockerfile`'da
hem `docker-compose.yml`'de tanımlıdır). Veritabanı bağlantısı koparsa konteyner `unhealthy` olur (bölüm 11). Uygulama açıldıktan sonra konteyner `healthy` olur; `docker compose ps` ile görülebilir.
PostgreSQL hazır olana kadar uygulama başlamaz (`depends_on` + `pg_isready` kontrolü).

## 6. Veritabanı ve Migration'lar (Flyway)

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

## 7. Yerelde Çalıştırma (Docker olmadan)
PostgreSQL'in `localhost:5432` üzerinde, `application.properties` içindeki bilgilerle çalışması gerekir:

```bash
mvn spring-boot:run
```

Testler H2 veritabanı ile çalışır. Test profili şemayı aynı Flyway migration'larıyla kurar
(demo kullanıcıları hariç), böylece her test çalışması migration'ları da doğrular:

```bash
mvn -B clean verify
```

## 8. CI
GitHub Actions (`.github/workflows/ci.yml`), `main` ve `develop` branch'lerine yapılan her push'ta ve
`main`'e açılan her PR'da JDK 17 ile `mvn -B clean verify` çalıştırır ve JaCoCo raporunu artifact olarak yükler.

### Güvenlik taraması
Ayrı bir workflow (`.github/workflows/security.yml`) aynı push ve PR'larda, ayrıca her Pazartesi 06:00'da (TSİ) çalışır:

| Job | Neyi tarar | Bulgu olursa |
|---|---|---|
| Secret Scan (Gitleaks) | Tüm git geçmişinde şifre, token ve anahtar | Job kırmızı olur |
| Code Scan (CodeQL) | Java kaynak kodu | Security > Code scanning sekmesine yazılır |
| Dependency & Image Scan (Trivy) | Dockerfile ayarları, Docker imajı ve JAR içindeki Maven bağımlılıkları (HIGH/CRITICAL) | Dockerfile hatasında job kırmızı olur; zafiyetler job özetine ve Security sekmesine yazılır, job'ı durdurmaz |

Gitleaks bir değer bulursa dosyadan silmek yetmez, geçmişte kalır: önce o şifreyi veya token'ı iptal edip yenileyin.

## 9. Sorun Giderme

| Belirti | Olası neden | Çözüm |
|---|---|---|
| `port is already allocated` | 8080 veya 5432 başka bir süreçte kullanılıyor | O süreci durdurun veya `docker-compose.yml` içindeki port eşleşmesini değiştirin |
| Uygulama db'ye bağlanamıyor | Eski volume farklı şifreyle oluşturulmuş | `docker compose down -v` ile volume'u silip yeniden başlatın |
| Build sırasında bağımlılık indirilemiyor | İnternet / proxy sorunu | Bağlantıyı kontrol edip `docker compose build --no-cache` deneyin |
| Giriş yapılamıyor | Veritabanı boş, hiç kullanıcı yok | Demo kullanıcılarıyla (`password123`) deneyin veya `/register` sayfasından kullanıcı oluşturun, `docker compose logs app` ile hatalara bakın |
| `Schema-validation: missing column/table` | Entity değişti ama migration eklenmedi | `db/migration` altına yeni `V<n>__...sql` ekleyin (bölüm 6) |
| `Validate failed: Migration checksum mismatch` | Uygulanmış bir migration dosyası değiştirilmiş | Dosyayı eski haline getirin, değişikliği yeni bir migration olarak yazın |
| Deploy script'i `POSTGRES_PASSWORD ... varsayılan değerde` diyor | `.env` örnekten kopyalandı, şifre değiştirilmedi | `.env` içinde güçlü bir şifre verin. Volume daha önce başka şifreyle oluşturulduysa bir alttaki satıra bakın |
| `required variable POSTGRES_PASSWORD is missing a value` | Üretim ayarları `.env` olmadan çalıştırıldı | `.env` oluşturup `POSTGRES_PASSWORD` tanımlayın |
| `services.db.ports ... !reset` / yaml hatası | Docker Compose 2.24'ten eski | Docker Desktop'ı / Compose eklentisini güncelleyin |
| Script `sağlıklı duruma geçmedi` diyerek çıkıyor | Uygulama açılamadı (migration, şema, SMTP ayarı vb.) veya yavaş sunucu | Script'in gösterdiği loglara bakın; yalnızca yavaşlıksa `--timeout 300` / `-Timeout 300` deneyin |
| `git pull başarısız` | Sunucudaki kodda yerel değişiklik var | `git status` ile kontrol edin; değişiklikleri geri alın veya `--skip-pull` kullanın |
| `/usr/bin/env: 'bash\r'` hatası | `deploy.sh` Windows satır sonlarıyla (CRLF) kaydedildi | `.gitattributes` bunu engeller; dosyayı `git checkout -- scripts/deploy.sh` ile yenileyin |
| `IllegalArgumentException: Set HELPDESK_MAIL_FROM` | E-posta açık ama gönderici adresi boş | `.env`'de `HELPDESK_MAIL_FROM` verin veya `HELPDESK_MAIL_ENABLED=false` yapın |
| Logda `Flyway upgrade recommended: PostgreSQL 16 ...` uyarısı | Spring Boot 3.2'nin Flyway sürümü (9.22) PG16'yı resmi olarak listelemiyor | Yalnızca uyarıdır; PostgreSQL 16 üzerinde test edildi ve çalışıyor |

## 10. Güvenlik Notları
- Varsayılan şifreler ve demo kullanıcıları (`db/seed`, şifre `password123`) yalnızca geliştirme içindir.
  Üretim ayarları (`docker-compose.prod.yml` / deploy script'i) bunları otomatik olarak kapatır.
- Üretimde PostgreSQL portu dışarı açılmaz ve `POSTGRES_PASSWORD` zorunludur.
- `/register` sayfası şu an kullanıcının kendi rolünü seçmesine izin veriyor (SRS bölüm 7, madde 5).
- `.env` dosyasını asla commit'lemeyin (`.gitignore`'da tanımlıdır).

## 11. İzleme ve Loglama

### Sağlık kontrolü ve metrikler
Uygulama, Spring Boot Actuator uçlarını ayrı bir yönetim portunda (**8081**) sunar:

| Adres | İçerik |
|---|---|
| `/actuator/health` | Genel durum ve bileşenler |
| `/actuator/health/readiness` | Uygulama ve veritabanı bağlantısı hazır mı (konteyner sağlık kontrolü bunu kullanır) |
| `/actuator/health/liveness` | Uygulama ayakta mı |
| `/actuator/prometheus` | Prometheus biçiminde metrikler |

Bu port giriş istemez, bu yüzden **dışarı açılmamalıdır**: `docker-compose.yml` içinde `ports` altına
eklemeyin. Docker dışında çalışırken yalnızca `localhost`'tan erişilir. Port `MANAGEMENT_PORT`, dinlenen
adres `MANAGEMENT_ADDRESS` ortam değişkeniyle değişir. Docker'da elle bakmak için:

```bash
docker compose exec app wget -qO- http://localhost:8081/actuator/health
```

Hazır gelen metriklere (HTTP istekleri, JVM, bağlantı havuzu, zamanlanmış görevler) ek olarak:

| Metrik | Açıklama |
|---|---|
| `helpdesk_requests{status}` | Duruma göre talep sayısı |
| `helpdesk_requests_active{sla}` | Çözülmemiş taleplerin SLA durumuna göre sayısı |

### Prometheus ve Grafana (isteğe bağlı)
`.env` dosyasına şunları yazıp uygulamayı veya deploy script'ini yeniden çalıştırın:

```bash
COMPOSE_PROFILES=monitoring
GRAFANA_ADMIN_PASSWORD=guclu-bir-sifre
```

- **Grafana:** `http://localhost:3000` (kullanıcı `admin`). "IT Help Desk" panosu hazır gelir.
- **Prometheus:** `http://localhost:9090`. Uyarılar `/alerts` sayfasındadır: uygulamaya erişilememesi,
  isteklerin %5'inden fazlasının sunucu hatası vermesi ve SLA ihlali.

İkisi de yalnızca kurulu oldukları bilgisayardan açılır. Uzak sunucuda SSH tüneli kullanın:
`ssh -L 3000:localhost:3000 kullanici@sunucu`. Uyarılar yalnızca bu sayfada görünür, e-posta gönderilmez.
`GRAFANA_ADMIN_PASSWORD` yalnızca ilk açılışta geçerlidir; şifreyi sonra Grafana içinden değiştirin.
Kapatmak için önce `docker compose --profile monitoring stop prometheus grafana` çalıştırın, sonra
`COMPOSE_PROFILES` satırını silin.

### Loglar
```bash
docker compose logs -f app                        # canlı izleme
docker compose logs app | grep "istek-kimligi"    # tek bir isteğin bütün satırları
```

| Olay | Örnek satır |
|---|---|
| Her istek (CSS/JS hariç) | `GET /requests/5 200 21ms` |
| Giriş | `login succeeded user=... ip=...` / `login failed reason=BadCredentialsException ip=...` |
| Audit kaydı oluşturan işlem | `audit action=STATUS_CHANGED entity=ServiceRequest#5 userId=2` |

Her satırda köşeli parantez içinde istek kimliği bulunur. Aynı kimlik yanıtın `X-Request-Id` başlığında da
döner; kullanıcı hata bildirdiğinde bu değerle ilgili satırlar ve hata ayrıntısı bulunur.

Şifreler, form alanları, sorgu parametreleri ve talep açıklamaları istek ve audit satırlarına yazılmaz. Hatalı
girişlerde kullanıcı adı da yazılmaz, çünkü bu alana yanlışlıkla şifre girilebilir.

Docker dışında dosyaya yazmak için `LOGGING_FILE_NAME=logs/helpdesk.log` verin. Dosyalar 10 MB'ta döner,
14 gün ve toplam 200 MB saklanır.
