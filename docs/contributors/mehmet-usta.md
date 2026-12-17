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

### Hafta 5 (23 - 29 Aralık) - Planlanan
- [ ] Performans optimizasyonu (pagination, caching)
- [ ] Güvenlik sıkılaştırma (CSRF, XSS, rate limiting)
- [ ] Entegrasyon testleri
- [ ] API dokümantasyonu
- [ ] Kod kapsama %80+

### Hafta 6 (30 Aralık - 5 Ocak) - Planlanan
- [ ] Final hata düzeltmeleri
- [ ] Deployment rehberi
- [ ] Sunum hazırlığı
- [ ] SRS dokümantasyonu (final)

## Commit Takvimi

| Gün | Planlanan İş |
|-----|-------------|
| Pazartesi | Yeni özellik geliştirme + testler |
| Çarşamba | Bug fix, refactoring, code review |
| Cuma | Entegrasyon, dokümantasyon, sprint review |
| Pazar (opsiyonel) | Haftalık özet, Jira board güncelleme |
