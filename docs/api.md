# API Dokümantasyonu (Swagger / OpenAPI)

Endpoint'lerin güncel listesi koddan üretilir (springdoc-openapi), bu dosyada tekrar edilmez.

| Adres | İçerik |
|---|---|
| `/swagger-ui.html` | Swagger arayüzü |
| `/v3/api-docs` | OpenAPI dokümanı (JSON) |
| `/v3/api-docs.yaml` | OpenAPI dokümanı (YAML) |

Bu adresler giriş yapmış her kullanıcıya açıktır. Yerelde demo kullanıcılarından biriyle
(ör. `zeynep.kaya` / `password123`) `/login` sayfasından giriş yapıp arayüzü açın.

## Bilinmesi gerekenler
- Uygulama JSON REST API değildir. GET istekleri HTML sayfası döndürür, POST istekleri form verisi alır
  ve başka bir sayfaya yönlendirir (302).
- Her POST isteği `_csrf` değerini içermelidir; içermeyen istek 403 alır. Bu yüzden Swagger arayüzünde
  **Try it out** yalnızca GET istekleri için açıktır.
- İş kuralı hataları (geçersiz durum geçişi, yetersiz rol) HTTP hata kodu olarak değil, yönlendirilen
  sayfada hata mesajı olarak gösterilir.

## Açma ve kapatma
`API_DOCS_ENABLED=false` arayüzü ve dokümanı kapatır (404). Üretim ayarlarında
(`docker-compose.prod.yml`) her zaman kapalıdır.

## Yeni endpoint ekleme (takım kuralı)
1. Controller sınıfına `@Tag(name = "...")`, metoda `@Operation(summary = "...")` ekleyin.
   `@Operation` olmayan endpoint dokümanda görünmez.
2. `OpenApiDocsTest`, belgelenmemiş endpoint varsa hangisi olduğunu söyleyerek başarısız olur.
3. Form alanları, CSRF, 302/403 yanıtları ve oturum gereksinimi `OpenApiConfig` tarafından otomatik eklenir.
4. Giriş gerektirmeyen yeni bir sayfa eklerseniz `SecurityConfig` ile birlikte `OpenApiConfig` içindeki
   `PUBLIC_PATHS` listesini de güncelleyin.
