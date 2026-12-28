# Contributor: Mehmet Usta

| Alan | Bilgi |
|------|-------|
| **Ad Soyad** | Mehmet Usta |
| **Öğrenci No** | 220315026 |
| **GitHub** | @mehmetusta03 |
| **Jira** | mehmetustasb (mehmetustasb.atlassian.net) |
| **Rol** | Proje Lideri / Full-Stack Developer |

## Sorumluluk Alanları

- Proje mimarisi ve Spring Boot yapılandırması
- Backend geliştirme (Service layer, Repository, Security)
- CI/CD pipeline (GitHub Actions, Docker)
- Jira board yönetimi ve sprint takibi
- Kod review ve merge işlemleri

## Haftalık Katkılar

### Hafta 1 (25 Nov - 1 Aralık)
- [x] Proje scaffold oluşturma (Spring Boot 3.2.1, Java 17)
- [x] Domain modelleri: ServiceRequest, User, enums
- [x] State machine pattern implementasyonu
- [x] SLA servisi ve deadline hesaplama
- [x] Repository katmanı ve TDD testleri
- [x] CI pipeline (GitHub Actions) + Docker yapılandırması
- **Commit:** e96ec2b - Initial project scaffold

### Hafta 2 (2 - 8 Aralık)
- [x] ServiceRequestService (iş mantığı katmanı)
- [x] Controller katmanı (CRUD operasyonları)
- [x] Thymeleaf UI - Kanban board görünümü
- [x] Spring Security (BCrypt, role-based auth)
- [x] 43 birim testi (TDD yaklaşımı)
- **Commit:** dec1d57 - Week 2: Service layer, controllers, Kanban UI and tests

### Hafta 3 (9 - 15 Aralık)
- [x] AuditLog modeli ve servisi
- [x] ReportingService (Kanban flow metrikleri)
- [x] EscalationService (öncelik yükseltme - Change Challenge)
- [x] Manager raporlama dashboard'u
- [x] Audit log görüntüleme sayfası
- [x] 25 yeni test (toplam 68)
- **Commit:** (bugün)

### Hafta 4 (16 - 22 Aralık)
- [x] **KAN-20** — In-app bildirim sistemi (NotificationType, Notification entity, NotificationService, NotificationController, notifications.html)
- [x] **KAN-22** — Yorum/not sistemi (Comment entity, CommentService, dahili not desteği, rol tabanlı görünürlük)
- [x] Bildirim entegrasyonu: ServiceRequestService'e durum değişikliği ve atama bildirimleri eklendi
- [x] Dashboard'a bildirim badge'i eklendi
- [x] 25 yeni test (12 bildirim + 13 yorum) — toplam 95
- [x] Kapsamlı UML diyagramları: Use Case, Class, ER, Sequence, State Machine, Architecture, Deployment
- [x] SRS v0.2 güncellemesi (bildirim FR-90–96, yorum FR-100–105)
- **Commit:** 0138bf8, bb1f07c

### Hafta 5 (23 - 29 Aralık)
- [x] **Pagination implementasyonu** — Repository, Service ve Controller katmanlarına Spring Data `Pageable` desteği eklendi
  - ServiceRequestRepository: `findAllByOrderByCreatedAtDesc`, `findByRequesterOrderByCreatedAtDesc`, `findByAssignedTechnicianOrderByCreatedAtDesc`, `findByFilters` (paginated)
  - NotificationRepository: `findByRecipientOrderByCreatedAtDesc` (paginated)
  - AuditLogRepository: `findAllByOrderByPerformedAtDesc`, `findByEntityTypeAndEntityIdOrderByPerformedAtDesc` (paginated)
  - Service katmanında paginated metotlar eklendi
  - DashboardController ve NotificationController'a `page`/`size` parametreleri eklendi
- [x] **Güvenlik sıkılaştırma**
  - `RateLimitFilter` — IP başına dakikada 100 istek sınırı (ConcurrentHashMap tabanlı)
  - `XssFilter` — Request parametrelerinden `<script>` tagları, event handler'lar ve `javascript:` protokolü temizleniyor
  - `SecurityConfig` güncellendi: X-XSS-Protection, X-Content-Type-Options, X-Frame-Options (SAMEORIGIN), HSTS, oturum yönetimi (max 3 session), CSRF koruması aktif
- [x] **Entegrasyon testleri** — 4 yeni test sınıfı
  - `SecurityIntegrationTest` — Auth, CSRF, güvenlik header'ları, rol tabanlı erişim (7 test)
  - `DashboardPaginationTest` — Sayfalama testleri (5 test)
  - `XssFilterTest` — XSS koruma testleri (3 test)
  - `RateLimitFilterTest` — Rate limit testleri (2 test)
- **Commit:** (Hafta 5)

### Hafta 6 (30 Aralık - 5 Ocak)
- [x] **Final hata düzeltmeleri**
  - `GlobalExceptionHandler` — `@ControllerAdvice` ile tüm hataları yakalar; kullanıcıya Türkçe hata mesajları, stack trace sızıntısı engellendi
  - `RateLimitFilter` bellek sızıntısı giderildi — eski IP bucket'ları periyodik olarak temizleniyor (`evictStaleBuckets`)
  - `ServiceRequestController.createRequest` — boş açıklama doğrulaması eklendi
  - `ServiceRequestController.addResolutionNotes` — EMPLOYEE rolü engellendi (yetki kontrolü)
  - `DashboardController` — sayfa boyutu sınırı (max 50), negatif sayfa numarası koruması
- [x] **Sunum hazırlığı** — Sunum taslağı ve zaman planı (docs/presentation-outline.md)
- [x] **Hata düzeltme testleri** — `BugFixIntegrationTest` (6 test): boş açıklama, yetki kontrolü, sayfalama sınırları
- **Commit:** (bugün)

## Commit Takvimi

| Gün | Planlanan İş |
|-----|-------------|
| Pazartesi | Yeni özellik geliştirme + testler |
| Çarşamba | Bug fix, refactoring, code review |
| Cuma | Entegrasyon, dokümantasyon, sprint review |
| Pazar (opsiyonel) | Haftalık özet, Jira board güncelleme |
