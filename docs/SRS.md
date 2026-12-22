# Yazılım Gereksinim Spesifikasyonu (SRS) — İlk Taslak

**Proje:** IT Help Desk & Service Request Workflow
**Sürüm:** 0.4 (taslak, Hafta 5)
**Ders:** Yazılım Mühendisliği — Güz 2026, Manisa Celal Bayar Üniversitesi, Bilgisayar Mühendisliği
**Takım:** Group 4 / Team 37
**Hazırlayan:** Ruhi Ensar Baştopçu (Documentation Engineer)

> Bu taslak, repodaki mevcut koddan (Hafta 1-4 çıktıları) çıkarılmıştır. Henüz gerçekleştirilmemiş
> özellikler "Planlanan" olarak işaretlenmiştir. Final sürüm Hafta 6'da hazırlanacaktır.

---

## 1. Giriş

### 1.1 Amaç
Bu doküman, IT Help Desk sisteminin işlevsel ve işlevsel olmayan gereksinimlerini tanımlar.

### 1.2 Kapsam
Sistem, bir kurumdaki çalışanların IT destek taleplerini (donanım, yazılım, erişim, ağ) oluşturmasını,
teknisyenlerin bu talepleri işlemesini ve yöneticilerin iş akışını SLA takibi ve raporlarla
izlemesini sağlayan, **Kanban** yöntemiyle çalışan web tabanlı bir uygulamadır.

### 1.3 Tanımlar
| Terim | Açıklama |
|---|---|
| Talep (Service Request) | Bir çalışanın açtığı IT destek kaydı |
| SLA | Önceliğe göre talebin çözülmesi gereken süre taahhüdü |
| WIP | Aynı anda devam eden iş sayısı (Work In Progress) |
| Cycle time | Çalışmanın başlamasından çözülmesine kadar geçen süre |
| Lead time | Talebin oluşturulmasından çözülmesine kadar geçen süre |
| Eskalasyon | Talebin önceliğinin otomatik olarak yükseltilmesi |
| Audit log | Tüm önemli işlemlerin değiştirilemez kaydı |

### 1.4 Teknoloji
Java 17, Spring Boot 3.2.1, Spring Security, Spring Data JPA, Spring Mail, Flyway, Thymeleaf, PostgreSQL 16 (üretim),
H2 (test), Maven, JaCoCo, GitHub Actions, Docker / Docker Compose.

---

## 2. Genel Tanım

### 2.1 Kullanıcı Rolleri
| Rol | Yetki özeti |
|---|---|
| **EMPLOYEE** | Talep oluşturur ve kendi taleplerini görüntüler. Talebi IN_PROGRESS veya RESOLVED durumuna alamaz. |
| **TECHNICIAN** | Kendisine atanan talepleri işler, durumu IN_PROGRESS ve RESOLVED yapar, çözüm notu ekler. |
| **MANAGER** | Teknisyen atar veya yeniden atar, `/manager/**` altındaki raporlara, audit log'a ve eskalasyon çalıştırmaya erişir. |

### 2.2 Varsayımlar
- Kullanıcılar kimlik doğrulaması yaparak giriş yapar (form tabanlı giriş).
- Sistem tek bir kuruma hizmet eder; çok kiracılı (multi-tenant) yapı kapsam dışıdır.

---

## 3. İşlevsel Gereksinimler

### 3.1 Kimlik Doğrulama ve Yetkilendirme
| ID | Gereksinim |
|---|---|
| FR-01 | Sistem kullanıcı adı ve şifre ile form tabanlı giriş sunmalıdır (`/login`). |
| FR-02 | Şifreler BCrypt ile saklanmalıdır. |
| FR-03 | Sistem bir kayıt sayfası sunmalıdır (`/register`). Mevcut gerçekleştirmede kullanıcı kendi rolünü seçebilmektedir (bkz. bölüm 7, madde 5). |
| FR-04 | `/login`, `/register` ve statik kaynaklar (`/css`, `/js`, `/images`) dışındaki tüm sayfalar kimlik doğrulaması gerektirmelidir. |
| FR-05 | `/manager/**` yalnızca MANAGER rolüne açık olmalıdır. |
| FR-06 | Başarılı girişten sonra kullanıcı `/dashboard` sayfasına yönlendirilmelidir; çıkışta `/login?logout` sayfasına dönmelidir. |

### 3.2 Talep Yönetimi
| ID | Gereksinim |
|---|---|
| FR-10 | Kullanıcı açıklama, kategori (HARDWARE, SOFTWARE, ACCESS, NETWORK) ve öncelikle talep oluşturabilmelidir (`/requests/new`). |
| FR-11 | Yeni talep OPEN durumunda oluşmalı; oluşturan kişi `requester` olarak kaydedilmelidir. |
| FR-12 | Kullanıcı talep detayını görüntüleyebilmelidir (`/requests/{id}`). |
| FR-13 | Talepler durum, öncelik, talep sahibi ve atanan teknisyene göre listelenebilmelidir. |
| FR-14 | Teknisyen çözüm notu ekleyebilmelidir (`/requests/{id}/resolve`). |

### 3.3 Durum Makinesi (Workflow)
| ID | Gereksinim |
|---|---|
| FR-20 | Talep durumları: OPEN, IN_PROGRESS, RESOLVED, CLOSED, REOPENED. |
| FR-21 | Geçerli geçişler: OPEN → IN_PROGRESS; IN_PROGRESS → RESOLVED; RESOLVED → CLOSED veya REOPENED; REOPENED → IN_PROGRESS. CLOSED son durumdur. |
| FR-22 | Geçersiz geçiş denemesi reddedilmeli ve hata bildirilmelidir. |
| FR-23 | EMPLOYEE rolü, talebi IN_PROGRESS veya RESOLVED durumuna geçirememelidir. |
| FR-24 | Her durum değişikliği audit log'a yazılmalıdır. |

```
OPEN ──► IN_PROGRESS ──► RESOLVED ──► CLOSED
              ▲              │
              │              ▼
              └──────── REOPENED
```

### 3.4 Teknisyen Atama
| ID | Gereksinim |
|---|---|
| FR-30 | Yalnızca MANAGER rolü teknisyen atayabilir veya yeniden atayabilir (`/requests/{id}/assign`). |
| FR-31 | Atama işlemi audit log'a (TECHNICIAN_ASSIGNED) yazılmalıdır. |

### 3.5 SLA Takibi
| ID | Gereksinim |
|---|---|
| FR-40 | SLA süreleri önceliğe göre: CRITICAL 4 saat, HIGH 8 saat, MEDIUM 24 saat, LOW 72 saat. |
| FR-41 | SLA son tarihi = oluşturulma zamanı + öncelik süresi. |
| FR-42 | SLA durumu: ON_TRACK (< %75), AT_RISK (%75 ve üzeri), BREACHED (%100 ve üzeri), MET (SLA süresi içinde çözülmüş). |
| FR-43 | Sistem açık taleplerin (OPEN, IN_PROGRESS, REOPENED) SLA durumlarını zamanlanmış bir görevle periyodik olarak yenilemelidir (varsayılan 60 saniye, `helpdesk.sla.refresh-ms`). |

### 3.6 Otomatik Eskalasyon
| ID | Gereksinim |
|---|---|
| FR-50 | AT_RISK durumunda ve teknisyeni olmayan talebin önceliği bir seviye yükseltilmelidir. |
| FR-51 | BREACHED durumundaki talebin önceliği bir seviye yükseltilmelidir. |
| FR-52 | Öncelik sırası: LOW → MEDIUM → HIGH → CRITICAL; CRITICAL aynı kalır. |
| FR-53 | RESOLVED ve CLOSED talepler eskale edilmemelidir. |
| FR-54 | Her eskalasyon audit log'a (PRIORITY_ESCALATED) yazılmalıdır. |
| FR-55 | MANAGER eskalasyon kontrolünü elle çalıştırabilmelidir (`POST /manager/reports/escalation/run`). |

### 3.7 Kanban Panosu
| ID | Gereksinim |
|---|---|
| FR-60 | Sistem talepleri durum sütunlarına göre Kanban panosunda göstermelidir (`/dashboard`, `/kanban`). |

### 3.8 Raporlama (MANAGER)
| ID | Gereksinim |
|---|---|
| FR-70 | Cycle time ve lead time (talep bazında ve ortalama) hesaplanmalıdır. |
| FR-71 | Work item age, throughput (tarih aralığına göre) ve mevcut WIP hesaplanmalıdır. |
| FR-72 | Talepler durum, öncelik ve kategoriye göre sayılarak dağılım olarak gösterilmelidir. |
| FR-73 | SLA uyum oranı ve SLA ihlali sayısı gösterilmelidir. |
| FR-74 | Teknisyen iş yükü gösterilmelidir. |
| FR-75 | Rapor sayfası (`/manager/reports`) KPI kartları ile özet sunmalıdır. |

### 3.9 Denetim Kaydı (Audit Log)
| ID | Gereksinim |
|---|---|
| FR-80 | Kayıt türleri: REQUEST_CREATED, STATUS_CHANGED, TECHNICIAN_ASSIGNED, PRIORITY_ESCALATED, RESOLUTION_ADDED, SLA_BREACHED, REQUEST_REOPENED. |
| FR-81 | Her kayıt işlemi yapan kullanıcıyı, zamanı, varlık tipini ve kimliğini, eski ve yeni değeri içermelidir. |
| FR-82 | MANAGER, audit kayıtlarını görüntüleyebilmelidir (`/manager/reports/audit`). |

### 3.10 Bildirim Sistemi (Hafta 4'te gerçekleştirildi)
| ID | Gereksinim |
|---|---|
| FR-90 | Durum değişikliğinde talep sahibi ve atanmış teknisyene uygulama içi bildirim gönderilmelidir. |
| FR-91 | Teknisyen atamasında hem teknisyene hem talep sahibine bildirim gönderilmelidir. |
| FR-92 | SLA uyarısı ve ihlali durumunda atanmış teknisyene bildirim gönderilmelidir. |
| FR-93 | Öncelik yükseltildiğinde ilgili kullanıcılara bildirim gönderilmelidir. |
| FR-94 | Kullanıcı bildirimlerini görüntüleyebilmeli, okundu işaretleyebilmeli ve silebilmelidir (`/notifications`). |
| FR-95 | Dashboard'da okunmamış bildirim sayısı badge olarak gösterilmelidir. |
| FR-96 | Bildirim tipleri: STATUS_CHANGED, TECHNICIAN_ASSIGNED, SLA_WARNING, SLA_BREACHED, COMMENT_ADDED, REQUEST_CREATED, PRIORITY_ESCALATED. |
| FR-97 | SLA durumu AT_RISK veya BREACHED olarak değiştiğinde bildirim, zamanlanmış SLA yenilemesi sırasında otomatik üretilmelidir. |

### 3.11 Yorum ve Dahili Not Sistemi (Hafta 4'te gerçekleştirildi)
| ID | Gereksinim |
|---|---|
| FR-100 | Kullanıcılar talep detay sayfasından yorum ekleyebilmelidir. |
| FR-101 | TECHNICIAN ve MANAGER dahili not (internal note) oluşturabilmelidir; EMPLOYEE oluşturamamalıdır. |
| FR-102 | Dahili notlar yalnızca TECHNICIAN ve MANAGER rollerine görünür olmalıdır; EMPLOYEE dahili notları görememeli. |
| FR-103 | Yorum eklendiğinde ilgili kullanıcılara bildirim gönderilmelidir (dahili notlarda yalnızca teknisyene). |
| FR-104 | Yorumu yalnızca yazan kişi veya MANAGER silebilmelidir. |
| FR-105 | Her yorum ekleme işlemi audit log'a (COMMENT_ADDED) yazılmalıdır. |

### 3.12 E-posta Bildirimleri (Hafta 4'te gerçekleştirildi)
| ID | Gereksinim |
|---|---|
| FR-110 | Uygulama içi bildirim üretildiğinde, alıcının bildirim e-posta adresi tanımlıysa ve e-posta bildirimleri açıksa aynı olay için e-posta gönderilmelidir (Spring Mail). |
| FR-111 | E-posta, veritabanı işlemi başarıyla tamamlandıktan (commit) sonra gönderilmelidir; geri alınan işlemler için e-posta gönderilmemelidir. |
| FR-112 | E-posta yalnızca talep numarası ve olay türünü içermeli, talep açıklaması gibi hassas ayrıntılar içermemelidir; kullanıcı ayrıntılar için uygulamaya yönlendirilmelidir. |
| FR-113 | E-posta gönderimi hatası uygulama işlemini bozmamalı, yalnızca loglanmalıdır. |
| FR-114 | E-posta gönderimi varsayılan olarak kapalı olmalı; `HELPDESK_MAIL_ENABLED=true` ve gönderen adresi (`HELPDESK_MAIL_FROM`) ile açılmalıdır. SMTP ayarları ortam değişkenleriyle verilmelidir. |
| FR-115 | Kullanıcı bildirim e-posta adresini `/notifications` sayfasından kaydedebilmeli veya boş bırakarak kaldırabilmelidir. |

### 3.13 Kullanıcı Profili (Hafta 4'te gerçekleştirildi, KAN-23)
| ID | Gereksinim |
|---|---|
| FR-120 | Giriş yapmış kullanıcı kendi profil sayfasını görüntüleyebilmelidir (`/profile`). |
| FR-121 | Kullanıcı ad soyad, bildirim e-posta adresi ve e-posta bildirimi açık/kapalı tercihini güncelleyebilmelidir (`POST /profile`). Ad soyad boş olamaz (en fazla 100 karakter); e-posta geçerli biçimde olmalıdır (en fazla 254 karakter). |
| FR-122 | Kullanıcı şifresini değiştirebilmelidir (`POST /profile/password`). Mevcut şifre doğrulanmalı, yeni şifre en az 8 karakter olmalı, tekrarıyla eşleşmeli ve mevcut şifreden farklı olmalıdır. |
| FR-123 | E-posta bildirimleri kapatıldığında uygulama içi bildirimler etkilenmemelidir. Tercih alanı boş olan (özellik öncesi açılmış) hesaplar için e-posta bildirimleri açık kabul edilmelidir. |
| FR-124 | Kullanıcı kendi rolünü ve kullanıcı adını profil sayfasından değiştirememelidir. |

### 3.14 API Dokümantasyonu (Hafta 5'te gerçekleştirildi, KAN-27)
| ID | Gereksinim |
|---|---|
| FR-130 | Tüm HTTP endpoint'leri OpenAPI biçiminde belgelenmeli ve Swagger arayüzünde gösterilmelidir (`/swagger-ui.html`, `/v3/api-docs`). |
| FR-131 | API dokümantasyonu yalnızca giriş yapmış kullanıcılara açık olmalı, üretim ortamında kapalı olmalıdır (`API_DOCS_ENABLED`). |

### 3.15 Planlanan İşlevler (Hafta 5-6)
- Sayfalama ve önbellekleme
- CSRF/XSS koruması ve rate limiting ile güvenlik sıkılaştırma

---

## 4. Veri Modeli

### 4.1 Varlıklar
**User** (`users`): id, username (benzersiz), password (BCrypt), fullName, role, notificationEmail
(isteğe bağlı), emailNotificationsEnabled (boş ise açık kabul edilir).

**ServiceRequest** (`service_requests`): id, category, description, status, priority, slaStatus,
slaDeadline, resolutionNotes, createdAt, updatedAt, resolvedAt, closedAt, requester (User),
assignedTechnician (User).

**AuditLog** (`audit_logs`): id, action, entityType, entityId, oldValue, newValue, details,
performedBy (User), performedAt.

**Notification** (`notifications`): id, type (NotificationType), title, message, read (boolean),
readAt, createdAt, recipient (User), relatedRequest (ServiceRequest).

**Comment** (`comments`): id, content (TEXT), internal (boolean), createdAt, updatedAt,
author (User), serviceRequest (ServiceRequest).

### 4.2 İlişkiler
- Bir User birçok ServiceRequest açabilir (requester).
- Bir teknisyen birçok ServiceRequest'e atanabilir (assignedTechnician).
- Bir AuditLog bir User tarafından (performedBy) üretilir.
- Bir User birçok Notification alabilir (recipient).
- Bir ServiceRequest birçok Notification ile ilişkilendirilebilir (relatedRequest).
- Bir User birçok Comment yazabilir (author).
- Bir ServiceRequest birçok Comment içerebilir.

### 4.3 Şema Yönetimi
Veritabanı şeması Flyway migration'ları ile sürümlenir (`src/main/resources/db/migration`, `V1__baseline_schema.sql`).
Hibernate şemayı değiştirmez, yalnızca entity'lerin şemayla uyumunu doğrular (`ddl-auto=validate`).
Demo kullanıcıları ayrı bir konumdaki `db/seed/V1_1__seed_demo_users.sql` ile yüklenir; üretimde
`FLYWAY_LOCATIONS=classpath:db/migration` verilerek kapatılabilir. Testler de şemayı aynı migration'larla kurar.

---

## 5. İşlevsel Olmayan Gereksinimler

| ID | Kategori | Gereksinim |
|---|---|---|
| NFR-01 | Güvenlik | Şifreler düz metin saklanmamalıdır (BCrypt). |
| NFR-02 | Güvenlik | Yetkisiz roller korumalı sayfalara erişememelidir. |
| NFR-03 | Güvenlik | Üretim ortamında veritabanı şifreleri koddan ayrı (ortam değişkeni) verilmelidir. |
| NFR-04 | Taşınabilirlik | Sistem `docker compose up --build` ile tek komutla ayağa kalkmalıdır. |
| NFR-05 | Test edilebilirlik | Birim ve entegrasyon testleri H2 veritabanı ile çalışmalıdır; JaCoCo kapsama raporu üretilmelidir. |
| NFR-06 | Süreklilik | Her push ve PR'da CI (build + test) otomatik çalışmalıdır. |
| NFR-07 | Bakım | Kod katmanlı olmalıdır (controller, service, repository, model). |
| NFR-08 | Denetlenebilirlik | Tüm durum değişiklikleri izlenebilir olmalıdır. |
| NFR-09 | Kullanılabilirlik | Arayüz mobil uyumlu (responsive) olmalıdır (Planlanan: Hafta 5'te kontrol). |
| NFR-10 | Gizlilik | E-posta bildirimleri hassas talep ayrıntılarını içermemeli; SMTP kimlik bilgileri ortam değişkenleriyle verilmelidir. |
| NFR-11 | Bakım | Şema değişiklikleri yalnızca sürümlü Flyway migration'larıyla yapılmalıdır. |

---

## 6. Sistem Mimarisi (Özet)

```
Tarayıcı ──► Controller (Spring MVC + Thymeleaf)
                │
                ▼
            Service katmanı (iş kuralları: durum makinesi, SLA, eskalasyon, raporlama, audit)
                │
                ▼
            Repository (Spring Data JPA)
                │
                ▼
            PostgreSQL (üretim) / H2 (test)   ◄── Flyway migration'ları

Olay akışı: NotificationService ──► EmailNotification olayı ──► (commit sonrası) NotificationEmailService ──► SMTP
Zamanlanmış görev: SlaNotificationScheduler ──► SLA durumlarını yeniler ve uyarı/ihlal bildirimi üretir
```

Dağıtım: Docker Compose ile iki servis (`db`: PostgreSQL 16, `app`: Spring Boot). E-posta ve Flyway ayarları
`app` servisine ortam değişkenleriyle verilir (`HELPDESK_MAIL_*`, `SPRING_MAIL_*`, `FLYWAY_LOCATIONS`).

---

## 7. Açık Noktalar ve Gözlemler

Kod incelenirken fark edilen, takımın karar vermesi gereken noktalar. Durumlar 17 Aralık 2026 tarihli
`main` dalına göre güncellenmiştir.

1. **Rol kontrolü kapsamı — Açık.** `StatusTransitionService` hâlâ yalnızca EMPLOYEE'nin IN_PROGRESS ve
   RESOLVED'a geçişini engelliyor. RESOLVED → CLOSED ve REOPENED geçişleri için rol sınırı yok; ayrıca bir
   teknisyenin kendisine atanmamış bir talebin durumunu değiştirmesini engelleyen kontrol de yok.
   `/requests/{id}/resolve` (çözüm notu) için de rol kontrolü bulunmuyor. Bilinçli bir karar mı, netleştirilmeli.
2. **Şema yönetimi — Çözüldü.** Flyway eklendi; şema `db/migration` altındaki sürümlü migration'larla
   yönetiliyor ve Hibernate `ddl-auto=validate` ile yalnızca doğrulama yapıyor (bkz. 4.3, NFR-11).
3. **Eskalasyon tetikleyicisi — Kısmen çözüldü.** SLA durum yenilemesi artık zamanlanmış görevle otomatik
   çalışıyor (FR-43). Öncelik eskalasyonu ise hâlâ yalnızca yöneticinin elle çalıştırmasıyla tetikleniyor;
   eskalasyonun da zamanlanması gerekip gerekmediği netleştirilmeli.
4. **Test kapsamı — Açık.** Hedef %80+ JaCoCo kapsamı (Hafta 5), mevcut kapsama oranı bu dokümanda ölçülmemiştir.
5. **Kayıtta rol seçimi — Açık.** `/register` formu hâlâ kullanıcının kendi rolünü (MANAGER dahil) seçmesine
   izin veriyor (`AuthController` rolü formdan alıyor). Bu, rol tabanlı yetkilendirmeyi fiilen etkisiz kılar;
   rolün yalnızca yönetici tarafından atanması düşünülmeli.
6. **Talep detayı erişimi — Açık.** `/requests/{id}` sayfasında hâlâ sahiplik kontrolü yok; giriş yapmış
   herhangi bir kullanıcı başkasının talebini, audit kayıtlarını ve (dahili notlar hariç) yorumlarını görebiliyor.
7. **Başlangıç verisi — Çözüldü.** `data.sql` kaldırıldı; demo kullanıcıları Flyway seed migration'ı
   (`db/seed/V1_1__seed_demo_users.sql`) ile yükleniyor ve `password123` ile eşleşen doğru BCrypt hash'i kullanılıyor.
8. **Bildirim sahipliği — Yeni, açık.** `/notifications/{id}/read` ve `/notifications/{id}/delete` işlemleri
   bildirimin oturumdaki kullanıcıya ait olup olmadığını kontrol etmiyor; kimliği bilinen başka bir kullanıcının
   bildirimi silinebilir veya okundu işaretlenebilir.

---

## 8. Revizyon Geçmişi

| Sürüm | Tarih | Açıklama |
|---|---|---|
| 0.1 | 11 Aralık 2026 | İlk taslak (Hafta 3), mevcut koddan çıkarıldı |
| 0.2 | 16 Aralık 2026 | Hafta 4 özellikleri eklendi: bildirim sistemi, yorum/not sistemi, Notification ve Comment varlıkları |
| 0.3 | 17 Aralık 2026 | E-posta bildirimleri (FR-110–115) ve kullanıcı profili (FR-120–124, KAN-23) eklendi; zamanlanmış SLA yenilemesi (FR-43, FR-97); User varlığına e-posta alanları ve Flyway şema yönetimi (4.3); NFR-10, NFR-11; açık noktalar koda göre güncellendi (2 ve 7 çözüldü, 3 kısmen, 8 yeni) |
| 0.4 | 22 Aralık 2026 | API dokümantasyonu (FR-130, FR-131, KAN-27) eklendi |
