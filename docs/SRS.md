# Yazılım Gereksinim Spesifikasyonu (SRS)

**Proje:** IT Help Desk & Service Request Workflow
**Sürüm:** 1.0 (final)
**Tarih:** 28 Aralık 2026
**Ders:** Yazılım Mühendisliği — Güz 2026, Manisa Celal Bayar Üniversitesi, Bilgisayar Mühendisliği
**Takım:** Group 4 / Team 37
**Hazırlayan:** Ruhi Ensar Baştopçu (Documentation Engineer)
**Jira:** KAN-32

> Bu sürüm, `main` dalının 25 Aralık 2026 tarihli `0e5869a` commit'indeki kodla karşılaştırılarak hazırlanmıştır.
> Gereksinimler sistemin hedeflenen davranışını tanımlar. Kodun bir gereksinimi tam karşılamadığı
> yerlerde **Kısmen** notu ve bölüm 9'daki ilgili maddeye bağlantı vardır.

## İçindekiler

1. [Giriş](#1-giriş)
2. [Genel Tanım](#2-genel-tanım)
3. [Use Case Modeli](#3-use-case-modeli)
4. [İşlevsel Gereksinimler](#4-işlevsel-gereksinimler)
5. [Veri Modeli](#5-veri-modeli)
6. [İşlevsel Olmayan Gereksinimler](#6-işlevsel-olmayan-gereksinimler)
7. [Sistem Mimarisi](#7-sistem-mimarisi)
8. [Test Raporu](#8-test-raporu)
9. [Bilinen Sınırlamalar ve Açık Noktalar](#9-bilinen-sınırlamalar-ve-açık-noktalar)
10. [Revizyon Geçmişi](#10-revizyon-geçmişi)

---

## 1. Giriş

### 1.1 Amaç
Bu doküman, IT Help Desk sisteminin işlevsel ve işlevsel olmayan gereksinimlerini, mimarisini ve test sonuçlarını tanımlar.
Hedef okuyucular: geliştirme ekibi, dersin değerlendiricileri ve sistemi devralacak kişiler.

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
| Cycle time | Bu sistemde: talebin oluşturulmasından çözülmesine (`resolvedAt`) kadar geçen süre (bkz. bölüm 9, madde 14) |
| Lead time | Bu sistemde: talebin oluşturulmasından kapatılmasına (`closedAt`) kadar geçen süre |
| Eskalasyon | Talebin önceliğinin otomatik olarak yükseltilmesi |
| Audit log | Önemli işlemlerin kaydı; uygulamada düzenleme veya silme işlevi yoktur |
| Dahili not | Yalnızca TECHNICIAN ve MANAGER rollerinin görebildiği yorum |

### 1.4 Teknoloji
| Alan | Teknoloji |
|---|---|
| Uygulama | Java 17, Spring Boot 3.2.1, Spring Security, Spring Data JPA, Spring Mail, Thymeleaf |
| Veritabanı | PostgreSQL 16 (geliştirme ve üretim), H2 (test), Flyway |
| Dokümantasyon | springdoc-openapi 2.5.0 (Swagger UI) |
| İzleme | Spring Boot Actuator, Micrometer, Prometheus, Grafana |
| Test | JUnit 5, Mockito, MockMvc, JaCoCo, Playwright, axe-core |
| CI/CD | Maven, GitHub Actions, Docker / Docker Compose, Gitleaks, CodeQL, Trivy |

### 1.5 İlgili Dokümanlar
| Doküman | İçerik |
|---|---|
| [deployment.md](deployment.md) | Kurulum, üretim ayarları, izleme |
| [api.md](api.md) | Swagger / OpenAPI kullanımı |
| [diagrams/](diagrams/) | Ayrıntılı UML diyagramları (Hafta 4). Bu dokümanla çeliştikleri yerde bu doküman geçerlidir. |
| [week5-ui-accessibility-report.md](week5-ui-accessibility-report.md) | Erişilebilirlik ve tarayıcı testleri |

---

## 2. Genel Tanım

### 2.1 Kullanıcı Rolleri
| Rol | Yetki özeti |
|---|---|
| **EMPLOYEE** | Talep oluşturur, kendi taleplerini listeler, yorum yazar, çözülen talebi kapatır veya yeniden açar. Talebi IN_PROGRESS veya RESOLVED durumuna alamaz. |
| **TECHNICIAN** | Kendisine atanan talepleri işler, durumu IN_PROGRESS ve RESOLVED yapar, çözüm notu ve dahili not ekler. |
| **MANAGER** | Tüm talepleri listeler. Teknisyen atar veya yeniden atar, `/manager/**` altındaki raporlara, audit log'a ve eskalasyon çalıştırmaya erişir. |

### 2.2 Varsayımlar
- Kullanıcılar kimlik doğrulaması yaparak giriş yapar (form tabanlı giriş).
- Üç rol de talep oluşturabilir.
- Sistem tek bir kuruma hizmet eder; çok kiracılı (multi-tenant) yapı kapsam dışıdır.
- Uygulama sunucu tarafında HTML üretir; JSON REST API sunmaz.
- Uygulama HTTP sunar; HTTPS gerekiyorsa önüne bir ters vekil sunucu (reverse proxy) konur.

---

## 3. Use Case Modeli

### 3.1 Use Case Diyagramı

```mermaid
graph LR
    E(["👤 Employee"])
    T(["👤 Technician"])
    M(["👤 Manager"])
    Z(["⏱ Zamanlayıcı"])
    V(["👤 Ziyaretçi"])

    subgraph SYS["IT Help Desk Sistemi"]
        subgraph ORTAK["Tüm roller"]
            UC1["UC1 Giriş / çıkış yap"]
            UC3["UC3 Talep oluştur"]
            UC4["UC4 Talepleri listele"]
            UC5["UC5 Talep detayını gör"]
            UC6["UC6 Yorum ekle / sil"]
            UC7["UC7 Bildirimleri yönet"]
            UC8["UC8 Profili yönet"]
            UC9["UC9 Kanban panosunu gör"]
            UC10["UC10 Talebi kapat / yeniden aç"]
        end
        subgraph DESTEK["Teknisyen ve yönetici"]
            UC11["UC11 İşe başla / çöz"]
            UC12["UC12 Çözüm notu ekle"]
            UC13["UC13 Dahili not ekle"]
        end
        subgraph YONETIM["Yalnızca yönetici"]
            UC14["UC14 Teknisyen ata"]
            UC15["UC15 Raporları gör"]
            UC16["UC16 Audit log'u gör"]
            UC17["UC17 Eskalasyonu çalıştır"]
        end
        UC2["UC2 Kayıt ol"]
        UC18["UC18 SLA durumlarını yenile"]
    end

    E --- ORTAK
    T --- ORTAK
    T --- DESTEK
    M --- ORTAK
    M --- DESTEK
    M --- YONETIM
    Z --- UC18
    V --- UC2
```

Bir aktörün bir gruba bağlanması, o gruptaki tüm use case'leri kullanabildiği anlamına gelir.

### 3.2 Use Case Listesi

| Use case | Aktör | Açıklama | Gereksinim |
|---|---|---|---|
| UC1 Giriş / çıkış yap | Tümü | Kullanıcı adı ve şifreyle oturum açma ve kapatma | FR-01, FR-06, FR-07 |
| UC2 Kayıt ol | Ziyaretçi | Yeni hesap oluşturma | FR-03 |
| UC3 Talep oluştur | Tümü | Açıklama, kategori ve öncelikle talep açma | FR-10, FR-11 |
| UC4 Talepleri listele | Tümü | Role göre: kendi, atanan veya tüm talepler | FR-13, FR-15 |
| UC5 Talep detayını gör | Tümü | Talep bilgisi, SLA, yorumlar, işlem geçmişi | FR-12 |
| UC6 Yorum ekle / sil | Tümü | Yorum yazma; yazan kişi veya yönetici siler | FR-100, FR-104 |
| UC7 Bildirimleri yönet | Tümü | Listeleme, okundu işaretleme, silme, e-posta adresi | FR-94, FR-115 |
| UC8 Profili yönet | Tümü | Ad soyad, e-posta tercihi ve şifre | FR-120 – FR-124 |
| UC9 Kanban panosunu gör | Tümü | Talepleri durum sütunlarında izleme | FR-60 |
| UC10 Talebi kapat / yeniden aç | Tümü | RESOLVED talebi CLOSED veya REOPENED yapma | FR-21 |
| UC11 İşe başla / çöz | Technician, Manager | IN_PROGRESS ve RESOLVED geçişleri | FR-21, FR-23 |
| UC12 Çözüm notu ekle | Technician, Manager | Yapılan çözümü yazma | FR-14 |
| UC13 Dahili not ekle | Technician, Manager | Çalışanın görmediği not | FR-101, FR-102 |
| UC14 Teknisyen ata | Manager | Atama ve yeniden atama | FR-30, FR-31 |
| UC15 Raporları gör | Manager | KPI'lar, akış metrikleri, SLA uyumu | FR-70 – FR-75 |
| UC16 Audit log'u gör | Manager | Tüm işlem kayıtları | FR-82 |
| UC17 Eskalasyonu çalıştır | Manager | Riskli taleplerin önceliğini yükseltme | FR-50 – FR-55 |
| UC18 SLA durumlarını yenile | Zamanlayıcı | Periyodik SLA değerlendirmesi ve uyarı bildirimi | FR-43, FR-97 |

### 3.3 Ayrıntılı Senaryolar

**UC3: Talep oluştur**

| | |
|---|---|
| Ön koşul | Kullanıcı giriş yapmıştır. |
| Ana akış | 1. Kullanıcı `/requests/new` formunu açar. 2. Açıklama, kategori ve öncelik girer. 3. Sistem talebi OPEN durumunda kaydeder ve SLA son tarihini hesaplar. 4. Sistem audit log'a REQUEST_CREATED yazar. 5. Kullanıcı `/dashboard` sayfasına döner. |
| Alternatif | Form açıklamayı zorunlu tutar ve 255 karakterle sınırlar. |
| Son koşul | Talep, sahibinin listesinde ve Kanban panosunun "Açık" sütununda görünür. |

**UC14 + UC11: Teknisyen ata ve talebi çöz**

| | |
|---|---|
| Ön koşul | Talep OPEN durumundadır. |
| Ana akış | 1. Yönetici teknisyen seçer; durum değişmez. 2. Teknisyen ve talep sahibi bildirim alır. 3. Teknisyen talebi IN_PROGRESS yapar. 4. Teknisyen çözüm notunu yazar ve talebi RESOLVED yapar. 5. Sistem SLA sonucunu MET veya BREACHED olarak belirler ve ilgilileri bilgilendirir. |
| Alternatif | 1a. Atamayı yapan yönetici değilse veya seçilen kişi teknisyen değilse işlem reddedilir. 3a. Geçiş geçersizse veya kullanıcı EMPLOYEE ise hata mesajı gösterilir, durum değişmez. |
| Son koşul | Talep RESOLVED durumundadır; atama ve durum değişiklikleri audit log'dadır. |

**UC10: Talebi kapat veya yeniden aç**

| | |
|---|---|
| Ön koşul | Talep RESOLVED durumundadır. |
| Ana akış | 1. Kullanıcı çözümü inceler. 2. Talebi CLOSED yapar. 3. Sistem kapanış zamanını kaydeder. |
| Alternatif | 2a. Sorun sürüyorsa talep REOPENED yapılır; çözüm zamanı silinir ve talep yeniden IN_PROGRESS durumuna alınabilir. |
| Son koşul | CLOSED son durumdur, geri alınamaz. |

**UC17: Eskalasyonu çalıştır**

| | |
|---|---|
| Ön koşul | Kullanıcı MANAGER rolündedir. |
| Ana akış | 1. Yönetici rapor sayfasında eskalasyonu başlatır. 2. Sistem çözülmemiş talepleri tarar. 3. Kurala uyan taleplerin önceliği bir seviye yükselir, audit log'a yazılır ve ilgililere bildirim gider. 4. Yükseltilen talep sayısı gösterilir. |
| Alternatif | 3a. Talep zaten CRITICAL ise öncelik değişmez; SLA'sı aşılmışsa rapor sayfasında yönetici uyarısı olarak listelenir. |

---

## 4. İşlevsel Gereksinimler

### 4.1 Kimlik Doğrulama ve Yetkilendirme
| ID | Gereksinim |
|---|---|
| FR-01 | Sistem kullanıcı adı ve şifre ile form tabanlı giriş sunmalıdır (`/login`). |
| FR-02 | Şifreler BCrypt ile saklanmalıdır. |
| FR-03 | Sistem bir kayıt sayfası sunmalıdır (`/register`). Rol, kullanıcının kendisi tarafından yükseltilememelidir. **Kısmen:** kayıt formunda rol serbestçe seçiliyor (bölüm 9, madde 5). |
| FR-04 | `/login`, `/register` ve statik kaynaklar (`/css`, `/js`, `/images`) dışındaki tüm sayfalar kimlik doğrulaması gerektirmelidir. |
| FR-05 | `/manager/**` yalnızca MANAGER rolüne açık olmalıdır. |
| FR-06 | Başarılı girişten sonra kullanıcı `/dashboard` sayfasına yönlendirilmelidir; çıkışta `/login?logout` sayfasına dönmelidir. |
| FR-07 | Çıkış, CSRF token'ı taşıyan bir POST isteğiyle yapılmalı ve oturumu sonlandırmalıdır. |

### 4.2 Talep Yönetimi
| ID | Gereksinim |
|---|---|
| FR-10 | Kullanıcı açıklama, kategori (HARDWARE, SOFTWARE, ACCESS, NETWORK) ve öncelikle talep oluşturabilmelidir (`/requests/new`). |
| FR-11 | Yeni talep OPEN durumunda oluşmalı; oluşturan kişi `requester` olarak kaydedilmelidir. |
| FR-12 | Yetkili kullanıcı talep detayını görüntüleyebilmelidir (`/requests/{id}`). **Kısmen:** sahiplik kontrolü yok (bölüm 9, madde 6). |
| FR-13 | Ana sayfa role göre listelemelidir: EMPLOYEE kendi taleplerini, TECHNICIAN kendisine atananları, MANAGER tüm talepleri görür. Durum, öncelik, kategori ve SLA durumuna göre filtreleme de sunulmalıdır. **Kısmen:** filtreleme servis katmanında var, arayüzde yok (madde 13). |
| FR-14 | TECHNICIAN ve MANAGER çözüm notu ekleyebilmelidir (`/requests/{id}/resolve`). **Kısmen:** kural yalnızca arayüzde uygulanıyor (madde 1). |
| FR-15 | Talep listeleri (varsayılan 10) ve bildirimler (varsayılan 20) sayfalanmalı, en yeni kayıt önce gelmelidir. |

### 4.3 Durum Makinesi (Workflow)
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

### 4.4 Teknisyen Atama
| ID | Gereksinim |
|---|---|
| FR-30 | Yalnızca MANAGER rolü teknisyen atayabilir veya yeniden atayabilir (`/requests/{id}/assign`). |
| FR-31 | Atama işlemi audit log'a (TECHNICIAN_ASSIGNED) yazılmalıdır. |

### 4.5 SLA Takibi
| ID | Gereksinim |
|---|---|
| FR-40 | SLA süreleri önceliğe göre: CRITICAL 4 saat, HIGH 8 saat, MEDIUM 24 saat, LOW 72 saat. |
| FR-41 | SLA son tarihi = oluşturulma zamanı + öncelik süresi. |
| FR-42 | SLA durumu: ON_TRACK (< %75), AT_RISK (%75 ve üzeri), BREACHED (%100 ve üzeri veya son tarihten sonra çözülmüş), MET (son tarihe kadar çözülmüş). |
| FR-43 | Sistem açık taleplerin (OPEN, IN_PROGRESS, REOPENED) SLA durumlarını zamanlanmış bir görevle periyodik olarak yenilemelidir (varsayılan 60 saniye, `helpdesk.sla.refresh-ms`). |

### 4.6 Otomatik Eskalasyon
| ID | Gereksinim |
|---|---|
| FR-50 | AT_RISK durumunda ve teknisyeni olmayan talebin önceliği bir seviye yükseltilmelidir. |
| FR-51 | BREACHED durumundaki talebin önceliği bir seviye yükseltilmelidir. |
| FR-52 | Öncelik sırası: LOW → MEDIUM → HIGH → CRITICAL; CRITICAL aynı kalır. |
| FR-53 | RESOLVED ve CLOSED talepler eskale edilmemelidir. |
| FR-54 | Her eskalasyon audit log'a (PRIORITY_ESCALATED) yazılmalıdır. |
| FR-55 | MANAGER eskalasyon kontrolünü elle çalıştırabilmelidir (`POST /manager/reports/escalation/run`). |
| FR-56 | CRITICAL öncelikli ve SLA'sı aşılmış talepler rapor sayfasında yönetici uyarısı olarak gösterilmelidir. |

### 4.7 Kanban Panosu
| ID | Gereksinim |
|---|---|
| FR-60 | Sistem talepleri durum sütunlarına göre Kanban panosunda göstermelidir (`/dashboard`, `/kanban`). All five statuses, including REOPENED, now appear in dedicated columns (issue 9 resolved; Week6RegressionTest). |

### 4.8 Raporlama (MANAGER)
| ID | Gereksinim |
|---|---|
| FR-70 | Cycle time ve lead time (talep bazında ve ortalama) hesaplanmalıdır. |
| FR-71 | Work item age, throughput (tarih aralığına göre) ve mevcut WIP hesaplanmalıdır. |
| FR-72 | Talepler durum, öncelik ve kategoriye göre sayılarak dağılım olarak gösterilmelidir. |
| FR-73 | SLA uyum oranı ve SLA ihlali sayısı gösterilmelidir. |
| FR-74 | Teknisyen iş yükü gösterilmelidir. |
| FR-75 | Rapor sayfası (`/manager/reports`) KPI kartları ile özet sunmalıdır. |

### 4.9 Denetim Kaydı (Audit Log)
| ID | Gereksinim |
|---|---|
| FR-80 | Kayıt türleri: REQUEST_CREATED, STATUS_CHANGED, TECHNICIAN_ASSIGNED, PRIORITY_ESCALATED, RESOLUTION_ADDED, SLA_BREACHED, REQUEST_REOPENED, COMMENT_ADDED. **Kısmen:** RESOLUTION_ADDED ve SLA_BREACHED tanımlı ama üretilmiyor (madde 12). |
| FR-81 | Her kayıt işlemi yapan kullanıcıyı, zamanı, varlık tipini ve kimliğini, eski ve yeni değeri içermelidir. |
| FR-82 | MANAGER, audit kayıtlarını görüntüleyebilmelidir (`/manager/reports/audit`). |

### 4.10 Bildirim Sistemi (KAN-20)
| ID | Gereksinim |
|---|---|
| FR-90 | Durum değişikliğinde talep sahibi ve atanmış teknisyene uygulama içi bildirim gönderilmelidir. |
| FR-91 | Teknisyen atamasında hem teknisyene hem talep sahibine bildirim gönderilmelidir. |
| FR-92 | SLA uyarısı ve ihlali durumunda atanmış teknisyene bildirim gönderilmelidir. |
| FR-93 | Öncelik yükseltildiğinde ilgili kullanıcılara bildirim gönderilmelidir. |
| FR-94 | Kullanıcı bildirimlerini görüntüleyebilmeli, okundu işaretleyebilmeli ve silebilmelidir (`/notifications`). Read/delete operations are restricted to the authenticated recipient (issue 8 resolved; Week6RegressionTest). |
| FR-95 | Menüde her sayfada okunmamış bildirim sayısı badge olarak gösterilmelidir. |
| FR-96 | Bildirim tipleri: STATUS_CHANGED, TECHNICIAN_ASSIGNED, SLA_WARNING, SLA_BREACHED, COMMENT_ADDED, REQUEST_CREATED, PRIORITY_ESCALATED. **Kısmen:** REQUEST_CREATED tanımlı ama üretilmiyor (madde 12). |
| FR-97 | SLA durumu AT_RISK veya BREACHED olarak değiştiğinde bildirim, zamanlanmış SLA yenilemesi sırasında otomatik üretilmelidir. |

### 4.11 Yorum ve Dahili Not Sistemi (KAN-22)
| ID | Gereksinim |
|---|---|
| FR-100 | Kullanıcılar talep detay sayfasından yorum ekleyebilmelidir. |
| FR-101 | TECHNICIAN ve MANAGER dahili not (internal note) oluşturabilmelidir; EMPLOYEE oluşturamamalıdır. |
| FR-102 | Dahili notlar yalnızca TECHNICIAN ve MANAGER rollerine görünür olmalıdır; EMPLOYEE dahili notları görememeli. |
| FR-103 | Yorum eklendiğinde ilgili kullanıcılara bildirim gönderilmelidir (dahili notlarda yalnızca teknisyene). |
| FR-104 | Yorumu yalnızca yazan kişi veya MANAGER silebilmelidir. |
| FR-105 | Her yorum ekleme işlemi audit log'a (COMMENT_ADDED) yazılmalıdır. |

### 4.12 E-posta Bildirimleri (KAN-21)
| ID | Gereksinim |
|---|---|
| FR-110 | Uygulama içi bildirim üretildiğinde, alıcının bildirim e-posta adresi tanımlıysa ve e-posta bildirimleri açıksa aynı olay için e-posta gönderilmelidir (Spring Mail). |
| FR-111 | E-posta, veritabanı işlemi başarıyla tamamlandıktan (commit) sonra gönderilmelidir; geri alınan işlemler için e-posta gönderilmemelidir. |
| FR-112 | E-posta yalnızca talep numarası ve olay türünü içermeli, talep açıklaması gibi hassas ayrıntılar içermemelidir; kullanıcı ayrıntılar için uygulamaya yönlendirilmelidir. |
| FR-113 | E-posta gönderimi hatası uygulama işlemini bozmamalı, yalnızca loglanmalıdır. |
| FR-114 | E-posta gönderimi varsayılan olarak kapalı olmalı; `HELPDESK_MAIL_ENABLED=true` ve gönderen adresi (`HELPDESK_MAIL_FROM`) ile açılmalıdır. SMTP ayarları ortam değişkenleriyle verilmelidir. |
| FR-115 | Kullanıcı bildirim e-posta adresini `/notifications` sayfasından kaydedebilmeli veya boş bırakarak kaldırabilmelidir. |

### 4.13 Kullanıcı Profili (KAN-23)
| ID | Gereksinim |
|---|---|
| FR-120 | Giriş yapmış kullanıcı kendi profil sayfasını görüntüleyebilmelidir (`/profile`). |
| FR-121 | Kullanıcı ad soyad, bildirim e-posta adresi ve e-posta bildirimi açık/kapalı tercihini güncelleyebilmelidir (`POST /profile`). Ad soyad boş olamaz (en fazla 100 karakter); e-posta geçerli biçimde olmalıdır (en fazla 254 karakter). |
| FR-122 | Kullanıcı şifresini değiştirebilmelidir (`POST /profile/password`). Mevcut şifre doğrulanmalı, yeni şifre en az 8 karakter olmalı, tekrarıyla eşleşmeli ve mevcut şifreden farklı olmalıdır. |
| FR-123 | E-posta bildirimleri kapatıldığında uygulama içi bildirimler etkilenmemelidir. Tercih alanı boş olan (özellik öncesi açılmış) hesaplar için e-posta bildirimleri açık kabul edilmelidir. |
| FR-124 | Kullanıcı kendi rolünü ve kullanıcı adını profil sayfasından değiştirememelidir. |

### 4.14 API Dokümantasyonu (KAN-27)
| ID | Gereksinim |
|---|---|
| FR-130 | Tüm HTTP endpoint'leri OpenAPI biçiminde belgelenmeli ve Swagger arayüzünde gösterilmelidir (`/swagger-ui.html`, `/v3/api-docs`). |
| FR-131 | API dokümantasyonu yalnızca giriş yapmış kullanıcılara açık olmalı, üretim ortamında kapalı olmalıdır (`API_DOCS_ENABLED`). |

### 4.15 İzleme ve Loglama
| ID | Gereksinim |
|---|---|
| FR-140 | Uygulama, veritabanı bağlantısını da kapsayan bir hazır olma kontrolü sunmalıdır (`/actuator/health/readiness`). |
| FR-141 | HTTP istekleri ile duruma ve SLA'ya göre talep sayıları Prometheus biçiminde sunulmalıdır (`/actuator/prometheus`). |
| FR-142 | Actuator ayrı bir portta (8081) çalışmalı ve bu port dışarıya yayınlanmamalıdır. |
| FR-143 | Her isteğe bir kimlik verilmeli; kimlik `X-Request-Id` başlığında ve log satırlarında bulunmalıdır. |
| FR-144 | Her istek için metot, yol, durum kodu ve süre loglanmalı; sorgu parametreleri ve form alanları loglanmamalıdır. |
| FR-145 | Başarılı ve başarısız girişler loglanmalı; başarısız girişte kullanıcı adı yazılmamalıdır. |
| FR-146 | İsteğe bağlı Prometheus ve Grafana servisleri, erişilemeyen uygulama, yüksek hata oranı ve SLA ihlali için uyarı göstermelidir. |

---

## 5. Veri Modeli

### 5.1 Varlıklar

```mermaid
erDiagram
    USERS ||--o{ SERVICE_REQUESTS : "açar (requester)"
    USERS |o--o{ SERVICE_REQUESTS : "atanır (technician)"
    USERS |o--o{ AUDIT_LOGS : "gerçekleştirir"
    USERS ||--o{ NOTIFICATIONS : "alır"
    USERS ||--o{ COMMENTS : "yazar"
    SERVICE_REQUESTS |o--o{ NOTIFICATIONS : "ilgili talep"
    SERVICE_REQUESTS ||--o{ COMMENTS : "içerir"
```

**User** (`users`): id, username (benzersiz), password (BCrypt), fullName, role, notificationEmail
(isteğe bağlı), emailNotificationsEnabled (boş ise açık kabul edilir).

**ServiceRequest** (`service_requests`): id, category, description (en fazla 255 karakter), status, priority, slaStatus,
slaDeadline, resolutionNotes, createdAt, updatedAt, resolvedAt, closedAt, requester (User),
assignedTechnician (User).

**AuditLog** (`audit_logs`): id, action, entityType, entityId, oldValue, newValue, details,
performedBy (User), performedAt. Talebe yabancı anahtarla değil, entityType ve entityId ile bağlanır.

**Notification** (`notifications`): id, type (NotificationType), title, message, read (boolean),
readAt, createdAt, recipient (User), relatedRequest (ServiceRequest).

**Comment** (`comments`): id, content (TEXT), internal (boolean), createdAt, updatedAt,
author (User), serviceRequest (ServiceRequest).

### 5.2 İlişkiler
- Bir User birçok ServiceRequest açabilir (requester).
- Bir teknisyen birçok ServiceRequest'e atanabilir (assignedTechnician).
- Bir AuditLog bir User tarafından (performedBy) üretilir.
- Bir User birçok Notification alabilir (recipient).
- Bir ServiceRequest birçok Notification ile ilişkilendirilebilir (relatedRequest).
- Bir User birçok Comment yazabilir (author).
- Bir ServiceRequest birçok Comment içerebilir.

### 5.3 Şema Yönetimi
Veritabanı şeması Flyway migration'ları ile sürümlenir (`src/main/resources/db/migration`, `V1__baseline_schema.sql`).
Hibernate şemayı değiştirmez, yalnızca entity'lerin şemayla uyumunu doğrular (`ddl-auto=validate`).
Demo kullanıcıları ayrı bir konumdaki `db/seed/V1_1__seed_demo_users.sql` ile yüklenir; üretimde
`FLYWAY_LOCATIONS=classpath:db/migration` verilerek kapatılabilir. Testler de şemayı aynı migration'larla kurar.

---

## 6. İşlevsel Olmayan Gereksinimler

| ID | Kategori | Gereksinim |
|---|---|---|
| NFR-01 | Güvenlik | Şifreler düz metin saklanmamalıdır (BCrypt). |
| NFR-02 | Güvenlik | Yetkisiz roller korumalı sayfalara erişememelidir. |
| NFR-03 | Güvenlik | Üretim ortamında veritabanı şifreleri koddan ayrı (ortam değişkeni) verilmelidir. |
| NFR-04 | Taşınabilirlik | Sistem `docker compose up --build` ile tek komutla ayağa kalkmalıdır. |
| NFR-05 | Test edilebilirlik | Birim ve entegrasyon testleri H2 veritabanı ile çalışmalı; JaCoCo satır kapsaması en az %80 olmalıdır. |
| NFR-06 | Süreklilik | Her push ve PR'da CI (build + test) otomatik çalışmalıdır. |
| NFR-07 | Bakım | Kod katmanlı olmalıdır (controller, service, repository, model). |
| NFR-08 | Denetlenebilirlik | Tüm durum değişiklikleri audit log ile izlenebilir olmalıdır. |
| NFR-09 | Kullanılabilirlik | Arayüz mobil uyumlu (responsive) olmalıdır ve yatay taşma yapmamalıdır. |
| NFR-10 | Gizlilik | E-posta bildirimleri hassas talep ayrıntılarını içermemeli; SMTP kimlik bilgileri ortam değişkenleriyle verilmelidir. |
| NFR-11 | Bakım | Şema değişiklikleri yalnızca sürümlü Flyway migration'larıyla yapılmalıdır. |
| NFR-12 | Güvenlik | Tüm POST istekleri CSRF token'ı gerektirmelidir. |
| NFR-13 | Güvenlik | Şablonlar kullanıcı girdisini kaçışlayarak göstermeli; ek önlem olarak istek parametrelerindeki script etiketleri, olay işleyicileri ve `javascript:` ifadeleri temizlenmelidir. |
| NFR-14 | Güvenlik | Yanıtlar `X-Content-Type-Options`, `X-Frame-Options`, `X-XSS-Protection` ve HTTPS üzerinde HSTS başlıklarını taşımalıdır. |
| NFR-15 | Güvenlik | Bir IP adresi dakikada en fazla 100 istek yapabilmeli, fazlası 429 almalıdır. **Kısmen:** giriş denemeleri kapsam dışı ve sınır aşılabiliyor (bölüm 9, madde 10). |
| NFR-16 | Güvenlik | Bir kullanıcı aynı anda en fazla 3 oturum açabilmelidir. |
| NFR-17 | Güvenlik | Kod, bağımlılıklar, Docker imajı ve git geçmişi `main` dalına her push'ta ve haftada bir otomatik taranmalıdır. |
| NFR-18 | Performans | 1.000 talepli test verisinde sayfalı sorguların p95 süresi 500 ms'nin altında olmalı ve sorgu başına en fazla 4 SQL çalışmalıdır. |
| NFR-19 | Erişilebilirlik | Arayüz WCAG 2.1 AA kurallarına uymalıdır (axe-core taramasında ihlal olmamalıdır). |
| NFR-20 | Uyumluluk | Arayüz Chromium, Firefox ve WebKit motorlarında, masaüstü ve mobilde çalışmalıdır. |
| NFR-21 | Gözlemlenebilirlik | Sistemin sağlığı, istek metrikleri ve talep sayıları dışarıdan izlenebilmelidir. |

---

## 7. Sistem Mimarisi

### 7.1 Katmanlı Mimari

```mermaid
graph TB
    B["Web tarayıcı"]

    subgraph APP["Spring Boot uygulaması"]
        subgraph FIL["İstek zinciri"]
            F1["RequestIdListener<br/>AccessLogFilter"] --> F2["Spring Security<br/>oturum, rol, CSRF"] --> F3["XssFilter"] --> F4["RateLimitFilter"]
        end
        subgraph WEB["Sunum: Controller + Thymeleaf"]
            C1["AuthController<br/>ProfileController"]
            C2["DashboardController<br/>ServiceRequestController"]
            C3["NotificationController"]
            C4["ReportController"]
        end
        subgraph SVC["İş mantığı: Service"]
            S1["UserService"]
            S2["ServiceRequestService<br/>StatusTransitionService<br/>SlaService"]
            S3["CommentService<br/>NotificationService"]
            S4["ReportingService<br/>EscalationService"]
            S5["AuditLogService"]
        end
        SCH["SlaNotificationScheduler"]
        ML["NotificationEmailService"]
        REPO["Veri erişimi: Spring Data JPA Repository"]
        ACT["Actuator :8081<br/>HelpdeskMetrics"]
    end

    DB[("PostgreSQL 16<br/>testlerde H2")]
    SMTP["SMTP sunucusu<br/>(isteğe bağlı)"]

    B -->|HTTP :8080| FIL
    FIL --> WEB
    WEB --> SVC
    SCH -->|60 sn| S2
    S3 -.->|commit sonrası olay| ML
    ML --> SMTP
    SVC --> REPO
    ACT --> REPO
    REPO --> DB
```

| Katman | Sorumluluk |
|---|---|
| Sunum | Form verisini alır, servisleri çağırır, HTML üretir. |
| İş mantığı | Durum makinesi, SLA, eskalasyon, bildirim, raporlama ve audit kuralları. Transaction sınırı buradadır. |
| Veri erişimi | JPA repository'leri; sayfalama ve filtre sorguları. |
| Şema | Flyway migration'ları; Hibernate yalnızca doğrular. |

### 7.2 Örnek Akış: Durum Değişikliği

```mermaid
sequenceDiagram
    actor K as Teknisyen
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant V as StatusTransitionService
    participant L as SlaService
    participant A as AuditLogService
    participant N as NotificationService
    participant E as NotificationEmailService

    K->>C: POST /requests/{id}/status (RESOLVED)
    C->>S: changeStatus(id, RESOLVED, rol, kullanıcı)
    S->>V: validateTransition(IN_PROGRESS, RESOLVED, rol)
    alt Geçiş geçersiz veya rol yetkisiz
        V-->>S: hata
        S-->>C: hata
        C-->>K: 302 /requests/{id} ve hata mesajı
    else Geçerli
        S->>L: evaluateSlaStatus(talep, şimdi)
        L-->>S: MET veya BREACHED
        S->>A: log(STATUS_CHANGED)
        S->>N: notifyStatusChange(...)
        S-->>C: güncel talep
        N-->>E: commit sonrası e-posta olayı (e-posta açıksa)
        C-->>K: 302 /requests/{id} ve başarı mesajı
    end
```

### 7.3 Dağıtım Mimarisi

```mermaid
graph LR
    U["Tarayıcı"] -->|:8080| APP
    subgraph HOST["Docker host (Docker Compose)"]
        APP["app<br/>Spring Boot, Java 17"]
        DB[("db<br/>PostgreSQL 16")]
        PR["prometheus<br/>127.0.0.1:9090"]
        GR["grafana<br/>127.0.0.1:3000"]
        APP -->|JDBC :5432| DB
        PR -->|metrikler :8081| APP
        GR --> PR
    end
    APP -.->|isteğe bağlı| SM["SMTP"]
```

- `prometheus` ve `grafana` yalnızca `COMPOSE_PROFILES=monitoring` ile çalışır.
- Üretim ayarları (`docker-compose.prod.yml`) veritabanı portunu ve Swagger arayüzünü kapatır, demo kullanıcılarını yüklemez ve güçlü bir veritabanı şifresi ister.
- Kurulum adımları [deployment.md](deployment.md) içindedir.

### 7.4 CI/CD

| İş akışı | Tetikleyici | Adımlar |
|---|---|---|
| CI Pipeline | `main` / `develop` push, `main`'e PR | Derleme, testler, JaCoCo raporu, Docker imajı kontrolü |
| Security Scan | Aynısı ve her Pazartesi 06:00 | Gitleaks (şifre sızıntısı), CodeQL (kod), Trivy (Dockerfile, imaj, bağımlılıklar) |

---

## 8. Test Raporu

**Week 6 regression update:** the [English test report](week6-regression-report.md) records a new verified baseline (179 tests), the failing regression tests, and the final 187 passing tests as of 28 December. The following historical results retain their original scope and revision.

### 8.1 Özet

| Ölçüt | Sonuç | Hedef |
|---|---|---|
| Maven testleri | **173 test, 173 başarılı**, 0 hata, 0 atlanan | Tümü başarılı |
| Satır kapsaması (JaCoCo) | **%93,7** (990 / 1.057) | %80 |
| Dal kapsaması (JaCoCo) | **%81,8** (239 / 292) | Hedef tanımlı değil |
| Tarayıcı testleri (Playwright) | **78 başarılı**, 0 hata, 2 atlanan | Tümü başarılı |
| axe-core erişilebilirlik ihlali | **0** | 0 |
| CI Pipeline | **Yeşil** | Yeşil |

**Kaynaklar:** Maven sonucu `0e5869a` commit'i için hem GitHub Actions'ta
([CI çalışması](https://github.com/mehmetusta03/it-helpdesk/actions/runs/51800433649), 25 Aralık) hem de
28 Aralık'taki ayrı bir çalıştırmada (`mvn -B clean verify`, Java 17) aynıdır. Kapsama ve performans değerleri
28 Aralık çalıştırmasındandır. Playwright ve axe sonuçları
[Hafta 5 raporundan](week5-ui-accessibility-report.md) alınmıştır, bu sürüm için yeniden çalıştırılmamıştır.
Playwright testleri CI'da çalışmaz.

### 8.2 Test Dağılımı

| Alan | Test sınıfları | Test |
|---|---|---:|
| Durum makinesi | RequestStatusTest, StatusTransitionServiceTest | 21 |
| Talep yönetimi | ServiceRequestServiceTest, ServiceRequestWorkflowIntegrationTest, DashboardPaginationTest | 22 |
| SLA ve eskalasyon | SlaServiceTest, EscalationServiceTest | 25 |
| Raporlama | ReportingServiceTest | 13 |
| Audit log | AuditLogServiceTest, AuditLogIntegrationTest | 5 |
| Bildirim ve e-posta | NotificationServiceTest, NotificationIntegrationTest | 16 |
| Yorum ve dahili not | CommentServiceTest | 13 |
| Kullanıcı, kayıt, profil | UserServiceTest, AuthControllerTest, ProfileIntegrationTest | 18 |
| Güvenlik | SecurityIntegrationTest, XssFilterTest, RateLimitFilterTest | 15 |
| Arayüz erişilebilirliği | UiAccessibilityTest | 8 |
| API dokümantasyonu | OpenApiDocsTest, OpenApiDisabledTest | 6 |
| İzleme ve loglama | MonitoringIntegrationTest | 7 |
| Veri erişimi ve performans | ServiceRequestRepositoryTest, ServiceRequestPerformanceTest | 4 |
| **Toplam** | **25 sınıf** | **173** |

### 8.3 Kapsama (paket bazında)

| Paket | Satır kapsaması |
|---|---:|
| `controller` | %95,3 |
| `model` | %94,3 |
| `service` | %93,6 |
| `config` | %92,7 |
| `monitoring` | %92,6 |
| `exception` | %100 |

### 8.4 Performans

1.000 talepli H2 verisinde, 5 ısınma sorgusundan sonra 30 ölçüm:

| Sorgu | p95 | Sınır | En fazla SQL |
|---|---:|---:|---:|
| Duruma ve önceliğe göre filtreli liste | 3,7 ms | 500 ms | 4 |
| Teknisyenin talep listesi | 10,8 ms | 500 ms | 4 |

Bu değerler bellek içi veritabanında yalnızca sorguyu ölçer; PostgreSQL veya eşzamanlı kullanıcı yükü testi değildir.

### 8.5 Güvenlik Taramaları (28 Aralık 2026)

| Araç | Sonuç |
|---|---|
| Gitleaks | 43 commit tarandı, sızıntı yok |
| CodeQL | Tarama tamamlandı; bulgular GitHub'da Security sekmesindedir ve bu raporda değerlendirilmemiştir |
| Trivy (Dockerfile) | HIGH / CRITICAL bulgu yok |
| Trivy (imaj) | **21 CRITICAL bulgu**, hepsi uygulamanın Java bağımlılıklarında (Tomcat, Spring, Thymeleaf, PostgreSQL sürücüsü). İşi durdurmaz, yalnızca raporlanır (bölüm 9, madde 11) |

### 8.6 Giderilen Hatalar

| Hata | Düzeltme |
|---|---|
| 23 Aralık: `XssFilterTest` ve `RateLimitFilterTest` içindeki 5 test, veritabanında olmayan `testuser` yüzünden hata verdi; CI dört çalışma boyunca kırmızı kaldı. | Testlere kullanıcı kurulumu eklendi (`2e1415d`, 24 Aralık). O günden beri CI yeşil. |
| Rapor sayfası, durum sayıları doluyken Thymeleaf hatası veriyordu. | İfade düzeltildi (`82856ff`). |
| Menüdeki çıkış bağlantısı 404 veriyor, oturum açık kalıyordu. | Çıkış, POST formuna çevrildi (`e676bbd`). |

### 8.7 Kapsam Dışı Kalanlar

- Yük ve eşzamanlılık testi yapılmadı.
- `RateLimitFilterTest` sınırın aşıldığı durumu (429) otomatik olarak sınamıyor.
- Otomatik testler H2 kullanır; PostgreSQL ile yalnızca Playwright testlerinde ve elle çalıştırmada doğrulama yapıldı.
- Gerçek bir SMTP sunucusuna e-posta gönderimi bu raporun hazırlığında denenmedi.

### 8.8 İzlenebilirlik

| Gereksinimler | Gerçekleştiren | Doğrulayan |
|---|---|---|
| FR-01 – FR-07 | SecurityConfig, AuthController, UserService | SecurityIntegrationTest, AuthControllerTest, UserServiceTest, Playwright (çıkış) |
| FR-10 – FR-15 | ServiceRequestController, DashboardController, ServiceRequestService | ServiceRequestServiceTest, ServiceRequestWorkflowIntegrationTest, DashboardPaginationTest |
| FR-20 – FR-24 | RequestStatus, StatusTransitionService | RequestStatusTest, StatusTransitionServiceTest |
| FR-30, FR-31 | ServiceRequestService | StatusTransitionServiceTest, ServiceRequestWorkflowIntegrationTest |
| FR-40 – FR-43 | SlaService, SlaNotificationScheduler | SlaServiceTest, NotificationIntegrationTest |
| FR-50 – FR-56 | EscalationService | EscalationServiceTest |
| FR-60 | ServiceRequestService, DashboardController, `kanban.html` | UiAccessibilityTest, Playwright, Week6RegressionTest |
| FR-70 – FR-75 | ReportingService, ReportController | ReportingServiceTest, ServiceRequestWorkflowIntegrationTest |
| FR-80 – FR-82 | AuditLogService | AuditLogServiceTest, AuditLogIntegrationTest |
| FR-90 – FR-97 | NotificationService, NotificationController | NotificationServiceTest, NotificationIntegrationTest, Week6RegressionTest |
| FR-100 – FR-105 | CommentService | CommentServiceTest |
| FR-110 – FR-115 | NotificationEmailService | NotificationIntegrationTest |
| FR-120 – FR-124 | ProfileController, UserService | ProfileIntegrationTest, UserServiceTest |
| FR-130, FR-131 | OpenApiConfig | OpenApiDocsTest, OpenApiDisabledTest |
| FR-140 – FR-145 | `monitoring` paketi | MonitoringIntegrationTest |
| FR-146 | `monitoring/` yapılandırması | Otomatik test yok |

---

## 9. Bilinen Sınırlamalar ve Açık Noktalar

Durumlar `0e5869a` commit'ine göredir. 1, 5, 6, 8, 9, 10 ve 15. maddeler 28 Aralık'ta uygulama üzerinde
geçici testlerle doğrulanmıştır; diğerleri kod incelemesine ve tarama sonuçlarına dayanır. Madde numaraları
önceki sürümlerle aynıdır. Issues 8 and 9 were later fixed and verified in the Week 6 regression update.

**Öncelik sırası önerisi:** Gerçek kullanımdan önce 5, 6, 1, 10 ve 11. maddeler kapatılmalıdır.

| # | Konu | Durum | Açıklama |
|---:|---|---|---|
| 1 | Durum ve çözüm notu yetkisi | **Açık** | Teknisyen, kendisine atanmamış talebin durumunu değiştirebiliyor. Herhangi bir çalışan, başkasının çözülmüş talebini yeniden açabiliyor. `/requests/{id}/resolve` rol kontrolü yapmıyor: arayüzde gizli olsa da bir çalışan doğrudan istekle çözüm notu yazabiliyor. |
| 2 | Şema yönetimi | Çözüldü | Flyway eklendi (bölüm 5.3). |
| 3 | Eskalasyon tetikleyicisi | Kısmen çözüldü | SLA yenilemesi zamanlanmış görevle çalışıyor. Öncelik eskalasyonu yalnızca yöneticinin elle çalıştırmasıyla tetikleniyor. |
| 4 | Test kapsaması | Çözüldü | %80 hedefi aşıldı: satır kapsaması %93,7 (bölüm 8.1). |
| 5 | Kayıtta rol seçimi | **Açık** | `/register` herkese açık ve MANAGER dahil her rol seçilebiliyor. Bu, rol tabanlı yetkilendirmeyi etkisiz kılar. En az 8 karakter şifre kuralı da kayıtta yalnızca tarayıcıda uygulanıyor. |
| 6 | Talep detayına erişim | **Açık** | Giriş yapmış herhangi bir kullanıcı, başkasının talebini, işlem geçmişini ve dahili olmayan yorumlarını görebiliyor. |
| 7 | Başlangıç verisi | Çözüldü | Demo kullanıcıları Flyway seed migration'ı ile yükleniyor. |
| 8 | Notification ownership | Resolved | Individual read and delete operations look up the notification by ID and authenticated recipient; regression tests verify that another user cannot mutate it. |
| 9 | REOPENED requests missing from boards | Resolved | Both boards render a dedicated reopened column; a regression test verifies that a reopened request remains visible until work resumes. |
| 10 | İstek sınırı | **Yeni, açık** | `RateLimitFilter`, Spring Security'den sonra çalıştığı için `POST /login` denemelerini saymıyor; şifre deneme saldırısını yavaşlatmıyor. Ayrıca `X-Forwarded-For` başlığı değiştirilerek sınır aşılabiliyor. |
| 11 | Güncel olmayan bağımlılıklar | **Yeni, açık** | Spring Boot 3.2.1 ile gelen kütüphanelerde bilinen CRITICAL zafiyetler var (bölüm 8.5). Sürüm yükseltilmeli. |
| 12 | Kullanılmayan kayıt türleri | **Yeni, açık** | Çözüm notu eklenmesi ve SLA ihlali audit log'a yazılmıyor (RESOLUTION_ADDED, SLA_BREACHED). Yeni talep için bildirim üretilmiyor (REQUEST_CREATED). |
| 13 | Filtreleme ve önbellekleme | **Yeni, açık** | Filtreleme sorgusu hazır ama arayüze bağlı değil. KAN-24'teki önbellekleme gerçekleştirilmedi. |
| 14 | Cycle time tanımı | **Yeni, açık** | Kod, cycle time'ı işe başlama anından değil oluşturma anından hesaplıyor. Kanban'daki yaygın tanımdan farklıdır ve bekleme süresini de içerir. |
| 15 | Eskalasyon sonrası SLA | **Yeni, açık** | Öncelik yükselince SLA son tarihi değişmiyor, ancak SLA durumu yeni önceliğin kısa süresine göre hesaplanıyor. Örnek: 55 saat önce açılmış LOW talep MEDIUM'a yükseltilince, son tarihi gelmediği halde BREACHED oluyor. |

---

## 10. Revizyon Geçmişi

| Sürüm | Tarih | Açıklama |
|---|---|---|
| 0.1 | 11 Aralık 2026 | İlk taslak (Hafta 3), mevcut koddan çıkarıldı |
| 0.2 | 16 Aralık 2026 | Hafta 4 özellikleri eklendi: bildirim sistemi, yorum/not sistemi, Notification ve Comment varlıkları |
| 0.3 | 17 Aralık 2026 | E-posta bildirimleri (FR-110–115) ve kullanıcı profili (FR-120–124, KAN-23) eklendi; zamanlanmış SLA yenilemesi (FR-43, FR-97); User varlığına e-posta alanları ve Flyway şema yönetimi (4.3); NFR-10, NFR-11; açık noktalar koda göre güncellendi (2 ve 7 çözüldü, 3 kısmen, 8 yeni) |
| 0.4 | 22 Aralık 2026 | API dokümantasyonu (FR-130, FR-131, KAN-27) eklendi |
| 1.0 | 28 Aralık 2026 | Final sürüm (KAN-32): use case modeli (bölüm 3), mimari diyagramları (bölüm 7) ve test raporu (bölüm 8) eklendi; Hafta 5 çıktıları işlendi (FR-07, FR-15, FR-56, FR-140–146, NFR-12–21); gereksinimler kodla karşılaştırılıp **Kısmen** karşılananlar işaretlendi; eski bölüm 3-8, 4-10 olarak yeniden numaralandı; açık noktalar güncellendi (4 çözüldü, 9-15 yeni) |
| 1.1 | 28 December 2026 | Week 6 regression update: resolved issues 8 and 9, updated requirement traceability and linked actual test evidence. |
