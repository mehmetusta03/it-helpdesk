# Contributor: Utku Yüksel

| Alan | Bilgi |
|------|-------|
| **Ad Soyad** | Utku Yüksel |
| **Öğrenci No** | 220315027 |
| **GitHub** | @utku-yuksel |
| **Jira** | (Jira hesabı eklenecek) |
| **Rol** | Backend Developer / Test Engineer |

## Sorumluluk Alanları

- Backend servis geliştirme
- Birim test ve entegrasyon testleri yazımı
- TDD (Test-Driven Development) uygulaması
- Veritabanı optimizasyonu
- Kod kalitesi ve code review

## Haftalık Katkılar

### Hafta 1 (25 Nov - 1 Aralık)
- [x] Projeyi clone etme ve geliştirme ortamı kurulumu
- [x] Domain model ve repository yapısını inceleme
- [x] Test framework altyapısını kavrama

### Hafta 2 (2 - 8 Aralık)
- [x] Service katmanı için ek testler
- [x] Edge case test senaryoları
- [x] H2 test veritabanı yapılandırması

### Hafta 3 (9 - 15 Aralık)
- [x] ReportingService testleri
- [x] EscalationService testleri
- [x] AuditLog entegrasyon testleri

### Hafta 4 (16 - 22 Aralık)
- [x] Bildirim servisi geliştirme (SLA uyarısı, ihlal ve öncelik yükseltme)
- [x] E-posta servis entegrasyonu (Spring Mail, olay şablonları ve kullanıcı tercihleri)
- [x] Bildirim testleri (SLA geçişleri, kullanıcı tercihleri, işlem geri alma ve SMTP hatası)

### Hafta 5 (23 - 29 Aralık)
- [x] Entegrasyon test suite (KAN-26) — MockMvc ile talep yaşam döngüsü, yetki kontrolleri, dahili notlar, bildirimler ve yönetici raporları. MVC ve JPA katman testleriyle kayıt formu, filtreler ve sayfalama doğrulandı.
- [x] Performans testleri — H2 üzerinde 1.000 taleple filtreli liste ve teknisyen kuyruğu ölçüldü. Her sorgu için 5 ısınma turundan sonra 30 ölçüm alındı. 20 kayıtlık sayfada her iki senaryo da 500 ms p95 ve en fazla 4 SQL sorgusu sınırını karşıladı.
- [x] Kod kapsama analizi ve iyileştirme (KAN-28) — Talep ekranı, SLA sınırları ve raporlama testleriyle JaCoCo satır kapsamı %84,67’den %93,10’a, dal kapsamı %72,54’ten %81,34’e yükseldi.

Java 17 ile `mvn -B clean verify` çalıştırıldığında 165 test geçti. Kapsama raporu `target/site/jacoco/index.html` dosyasında üretilir. Performans ölçümlerini tekrarlamak için `mvn -Dtest=ServiceRequestPerformanceTest test` komutunun çıktısındaki `PERF` satırlarına bakılabilir.

### Hafta 6 (30 Aralık - 5 Ocak) — Completed early on 28 December
- [x] Regression tests — added six HTTP integration tests and two service unit tests. Final Java 17/Maven verification: all 187 passed.
- [x] Test report — [Week 6 regression report](../week6-regression-report.md) documents actual baseline, red and green runs, coverage and limitations.
- [x] Bug-fix support — resolved SRS issues 8 and 9: notification recipient ownership and missing REOPENED board column. Updated SRS traceability and notification diagrams.

AI-assisted implementation and verification are documented in the report; individual review and explanation remain the student's responsibility.

## Commit Takvimi

| Gün | Planlanan İş |
|-----|-------------|
| Pazartesi | Test yazımı, backend geliştirme |
| Çarşamba | Bug fix, code review |
| Cuma | Entegrasyon testleri, refactoring |
