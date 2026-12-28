# IT Help Desk — Proje Sunumu Taslağı

## 1. Proje Tanıtımı (2 dk)
- **Proje Adı:** IT Help Desk and Service Request Workflow
- **Metodoloji:** Kanban (WIP limitleri, akış metrikleri, sürekli teslimat)
- **Teknoloji Yığını:** Java 17, Spring Boot 3.2.1, PostgreSQL 16, Thymeleaf, Docker
- **Ekip:** Mehmet Usta (Proje Lideri), Burakhan Gültoplar (Frontend), Utku Yüksel (Test), Ruhi Ensar Baştopçu (DevOps)

## 2. Mimari Genel Bakış (3 dk)
- Katmanlı mimari: Controller → Service → Repository → PostgreSQL
- Spring Security ile rol tabanlı yetkilendirme (EMPLOYEE, TECHNICIAN, MANAGER)
- State machine pattern ile talep yaşam döngüsü (OPEN → IN_PROGRESS → RESOLVED → CLOSED/REOPENED)
- SLA servisi: Önceliğe göre otomatik deadline hesaplama (CRITICAL: 4s, HIGH: 8s, MEDIUM: 24s, LOW: 72s)
- Diyagramlar: Use Case, Class, ER, Sequence, State Machine, Architecture, Deployment

## 3. Özellikler ve Demo (5 dk)
### Temel Özellikler
- Talep oluşturma, durum değiştirme, teknisyen atama
- Kanban board görünümü (sütunlara göre talep dağılımı)
- Bildirim sistemi (in-app + opsiyonel e-posta)
- Yorum ve dahili not sistemi (rol tabanlı görünürlük)
- Kullanıcı profili ve şifre değiştirme

### Gelişmiş Özellikler
- SLA takibi ve otomatik eskalasyon (Change Challenge)
- Yönetici raporlama dashboard'u (KPI kartları, akış metrikleri)
- Audit log — tüm işlemlerin izlenebilirliği
- Sayfalama (pagination) tüm listelerde
- Güvenlik: XSS filtresi, rate limiter, CSRF, güvenlik header'ları
- API dokümantasyonu (Swagger/OpenAPI)
- Monitoring (Prometheus + Grafana)

## 4. Kalite Güvence (2 dk)
- **TDD yaklaşımı:** Red-Green-Refactor döngüsü
- **Test sayısı:** 170+ birim ve entegrasyon testi
- **Kod kapsamı:** JaCoCo — satır %93, dal %81
- **CI/CD:** GitHub Actions — her push'ta otomatik build + test
- **Güvenlik tarama:** Otomatik dependency ve kod güvenlik analizi
- **Performans testi:** 1.000 kayıt ile sayfalama doğrulaması (<500ms p95)

## 5. Kanban Metrikleri (2 dk)
- Jira board: 6 haftalık sprint takibi
- Haftalık commit dağılımı (ekip üyesi başına 2-3 gün)
- WIP limitleri ve akış verimliliği
- Sprint report sonuçları

## 6. Deployment (1 dk)
- Docker Compose ile tek komutla kurulum
- Production overlay (docker-compose.prod.yml)
- Flyway ile veritabanı migration
- Çevre değişkenleri ile yapılandırma

## 7. Öğrenilen Dersler ve Sonuç (1 dk)
- Kanban ile sürekli teslimat avantajları
- State machine pattern'in karmaşık iş akışlarını yönetimdeki faydası
- TDD'nin kaliteli kod üretmedeki etkisi
- Ekip çalışması ve görev dağılımı deneyimi

---

## Sunum Notları

| Slayt | İçerik | Süre |
|-------|--------|------|
| 1 | Kapak: Proje adı, ekip, tarih | — |
| 2-3 | Proje tanıtımı ve teknoloji yığını | 2 dk |
| 4-5 | Mimari diyagramlar (Architecture + Deployment) | 3 dk |
| 6-9 | Canlı demo / ekran görüntüleri | 5 dk |
| 10-11 | Test ve CI/CD sonuçları | 2 dk |
| 12 | Jira Kanban metrikleri | 2 dk |
| 13 | Deployment | 1 dk |
| 14 | Sonuç ve sorular | 1 dk |

**Toplam:** ~16 dakika (soru-cevap hariç)
