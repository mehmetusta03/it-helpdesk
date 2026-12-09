# Jira Kanban Board Kurulum Rehberi

## 1. Proje Oluşturma

1. [Jira](https://www.atlassian.com/software/jira/free) ücretsiz plan ile hesap aç
2. **Create Project** → **Kanban** board seç
3. Proje adı: `IT Help Desk` | Key: `ITHD`
4. Hocaya davet: **Project Settings → People → Add people** ile hocanın mail adresini ekle (Viewer rolü)

## 2. Workflow Tanımlama

Board Settings → Columns:

| Sütun | WIP Limit | Açıklama |
|-------|-----------|----------|
| Backlog | - | Planlanmış ama başlanmamış işler |
| Ready | 4 | Gereksinim ve kabul kriterleri tanımlanmış, geliştirmeye hazır |
| In Progress | 3 | Aktif geliştirme + TDD (Red-Green-Refactor) |
| Code Review | 2 | PR açılmış, review bekliyor |
| Testing | 2 | CI geçmiş, test ediliyor |
| Done | - | Tamamlanmış, merge edilmiş |

### WIP Limit Politikası
- **WIP = 3** (In Progress): Ekipte 4 kişi, aynı anda max 3 iş paralel
- **WIP = 2** (Code Review): Review birikmesini önlemek için
- **WIP = 2** (Testing): Test darboğazını engellemek için
- WIP ihlali olduğunda: Yeni iş çekmeden önce mevcut işi bitir
- Pull politikası: "Sağdan çek" — Done'a en yakın işi önce bitir

## 3. Issue Types

| Tip | Açıklama | Örnek |
|-----|----------|-------|
| Story | Kullanıcı hikayesi | "Çalışan olarak yeni servis talebi oluşturabilmeliyim" |
| Task | Teknik görev | "Docker Compose konfigürasyonu" |
| Bug | Hata | "SLA hesaplaması hafta sonu saatleri sayıyor" |
| Improvement | İyileştirme | "Dashboard yükleme süresi optimizasyonu" |

## 4. Eklenecek Kartlar (Hafta bazlı)

### Hafta 1 (Tamamlandı ✅)
- ITHD-1: Proje scaffold ve Maven konfigürasyonu [Task] ✅
- ITHD-2: Domain modelleri (User, ServiceRequest, Enums) [Task] ✅
- ITHD-3: Status geçiş makinesi (State Machine) [Story] ✅
- ITHD-4: SLA hesaplama servisi [Story] ✅
- ITHD-5: Repository katmanı [Task] ✅
- ITHD-6: TDD — Transition ve SLA testleri [Task] ✅
- ITHD-7: CI pipeline (GitHub Actions) [Task] ✅
- ITHD-8: Docker ve docker-compose konfigürasyonu [Task] ✅
- ITHD-9: Seed data (kullanıcılar) [Task] ✅

### Hafta 2 (Tamamlandı ✅)
- ITHD-10: ServiceRequestService — iş mantığı katmanı [Story] ✅
- ITHD-11: UserService ve CustomUserDetailsService [Story] ✅
- ITHD-12: Spring Security konfigürasyonu [Task] ✅
- ITHD-13: AuthController — giriş/kayıt [Story] ✅
- ITHD-14: DashboardController — rol bazlı dashboard [Story] ✅
- ITHD-15: ServiceRequestController — CRUD işlemleri [Story] ✅
- ITHD-16: Thymeleaf UI — Kanban board görünümü [Story] ✅
- ITHD-17: CSS ve responsive tasarım [Task] ✅
- ITHD-18: TDD — Service ve Controller testleri [Task] ✅

### Hafta 3 (Şu an)
- ITHD-19: Raporlama servisi — flow metrikleri [Story]
- ITHD-20: Filtreleme ve arama API'si [Story]
- ITHD-21: SLA Dashboard ve istatistikler [Story]
- ITHD-22: AuditLog modeli ve servisi [Story]
- ITHD-23: Priority Escalation (öncelik yükseltme) [Story]
- ITHD-24: Kanban flow metrik hesaplama [Task]
- ITHD-25: TDD — Report ve Escalation testleri [Task]

### Hafta 4
- ITHD-26: Bildirim sistemi (in-app) [Story]
- ITHD-27: Email bildirim entegrasyonu [Story]
- ITHD-28: Yorum/not sistemi [Story]
- ITHD-29: Kullanıcı profil yönetimi [Story]
- ITHD-30: TDD — Notification testleri [Task]

### Hafta 5
- ITHD-31: Performans optimizasyonu (pagination, caching) [Improvement]
- ITHD-32: Security hardening (CSRF, XSS, rate limiting) [Improvement]
- ITHD-33: Integration testleri [Task]
- ITHD-34: API dokümantasyonu [Task]
- ITHD-35: Code coverage %80+ hedefi [Task]

### Hafta 6
- ITHD-36: Final bug fix ve polish [Task]
- ITHD-37: Deployment guide ve kullanım kılavuzu [Task]
- ITHD-38: Sunum hazırlığı [Task]
- ITHD-39: SRS dokümantasyonu (final) [Task]

## 5. Kanban Flow Metrikleri (Hocaya göstermek için)

Her kartın şu bilgileri içermesi lazım:
- **Created date**: Kartın oluşturulduğu tarih
- **Started date**: "In Progress"a alındığı tarih
- **Completed date**: "Done"a taşındığı tarih
- **Cycle Time** = Completed - Started (gün)
- **Lead Time** = Completed - Created (gün)

### Jira'da Rapor Oluşturma
1. **Board → Reports → Cumulative Flow Diagram** — Darboğaz analizi
2. **Board → Reports → Control Chart** — Cycle time dağılımı
3. **Dashboard widget** → "Average Cycle Time" ekle

### Darboğaz Analizi (Raporda yazmak için)
- Code Review'da birikim varsa → "Review darboğazı tespit ettik, pair review uyguladık"
- Testing'de birikim varsa → "Test otomasyonunu artırdık"

## 6. Label'lar

| Label | Renk | Kullanım |
|-------|------|----------|
| `tdd` | Yeşil | TDD ile geliştirilen kartlar |
| `security` | Kırmızı | Güvenlik ile ilgili |
| `performance` | Mavi | Performans iyileştirme |
| `ui` | Mor | Arayüz geliştirme |
| `backend` | Turuncu | Backend geliştirme |
| `documentation` | Gri | Dokümantasyon |
| `change-challenge` | Sarı | Hocanın istediği değişiklik |

## 7. Önemli Notlar

- Her commit mesajında Jira kartı referansı ver: `ITHD-19: Add reporting service`
- Her PR açıldığında kart numarası yaz
- Haftada en az 1 kez board'u güncelle
- Retrospective notlarını Jira'da veya Confluence'da kaydet
- **Flow metrikleri**: Throughput (haftalık kaç kart Done'a taşındı), ortalama cycle time
