# IT Help Desk — Kullanıcı Rehberi

Bu rehber IT Help Desk uygulamasını kullanan **çalışanlar**, **teknisyenler** ve **yöneticiler**
içindir. Her rol için en sık yapılan işler adım adım anlatılıyor.

**İçindekiler**

1. [Giriş ve hesap](#1-giriş-ve-hesap)
2. [Ekranı tanıyın](#2-ekranı-tanıyın)
3. [Çalışan: talep açma ve takip](#3-çalışan-talep-açma-ve-takip)
4. [Teknisyen: talepleri çözme](#4-teknisyen-talepleri-çözme)
5. [Yönetici: atama, raporlar ve denetim](#5-yönetici-atama-raporlar-ve-denetim)
6. [Bildirimler](#6-bildirimler)
7. [Profil ve şifre](#7-profil-ve-şifre)
8. [Talep durumları ve SLA](#8-talep-durumları-ve-sla)
9. [Sık sorulan sorular](#9-sık-sorulan-sorular)

---

## 1. Giriş ve hesap

![Giriş ekranı](images/guide/01-login.png)

1. Tarayıcınızda uygulamanın adresini açın (yerel kurulumda `http://localhost:8080`).
2. **Kullanıcı Adı** ve **Şifre** alanlarını doldurup **Giriş Yap** düğmesine basın.
3. Hesabınız yoksa **Kayıt Ol** bağlantısından ad soyad, kullanıcı adı, en az 8 karakterlik
   bir şifre ve rolünüzü girerek hesap açın.

> **Demo hesapları** (yalnızca demo kurulumunda vardır, tümünün şifresi `password123`):
>
> | Kullanıcı adı | Rol |
> |---|---|
> | `ahmet.yilmaz` | Çalışan |
> | `elif.demir`, `can.ozturk` | Teknisyen |
> | `zeynep.kaya` | Yönetici |

İşiniz bitince sağ üstteki **Çıkış** düğmesine basın. Uzun süre işlem yapmazsanız oturum kendiliğinden
kapanır ve giriş ekranında "Oturumunuz sona erdi" mesajını görürsünüz.

## 2. Ekranı tanıyın

Her sayfanın üstünde aynı menü bulunur:

| Menü | Ne işe yarar |
|---|---|
| **Dashboard** | Ana sayfa: kanban özeti ve size ait talepler |
| **Kanban Board** | Tüm taleplerin durum sütunlarına göre görünümü |
| **+ Yeni Talep** | Yeni bir destek talebi açar |
| **🔔 Bildirimler** | Bildirimleriniz. Kırmızı rakam okunmamış bildirim sayısını gösterir. |
| **Raporlar / Denetim Kayıtları** | Yalnızca yöneticilerde görünür |
| **👤 Adınız** | Profil sayfanız. Yanındaki etiket rolünüzü gösterir. |
| **Çıkış** | Oturumu kapatır |

Telefonda menü tek satır hâlinde görünür; diğer öğeler için menüyü sola kaydırın.

![Mobil görünüm](images/guide/11-mobile-dashboard.png)

**Klavyeyle kullanım:** Sayfa açıldıktan sonra ilk **Tab** tuşu "İçeriğe geç" bağlantısını gösterir.
**Enter**'a basınca menü atlanır ve doğrudan sayfa içeriğine geçilir.

## 3. Çalışan: talep açma ve takip

### Yeni talep açma

![Yeni talep formu](images/guide/03-new-request.png)

1. Menüden **+ Yeni Talep**'e tıklayın.
2. **Kategori** seçin:
   - Donanım
   - Yazılım
   - Erişim / Yetki
   - Ağ
3. **Öncelik** seçin. Parantez içindeki süre, talebin çözülmesi gereken en geç süreyi (SLA) gösterir.
   Ayrıntılar için [Bölüm 8](#8-talep-durumları-ve-sla)'e bakın.
4. **Açıklama** alanına sorunu yazın (en fazla 255 karakter). Ne olduğunu, ne zaman başladığını ve hangi
   cihazda olduğunu yazmak çözümü hızlandırır.
5. **Talep Oluştur**'a basın. Dashboard'a dönersiniz ve "Talep başarıyla oluşturuldu" mesajını görürsünüz.

### Taleplerinizi takip etme

![Çalışan dashboard'u](images/guide/02-dashboard-employee.png)

Dashboard'daki **Taleplerim** tablosu açtığınız tüm talepleri gösterir:

- atanan teknisyen
- öncelik
- durum
- SLA durumu

Tablo 10 talepten uzunsa altındaki **Önceki / Sonraki** düğmeleriyle sayfalar arasında geçin.
Bir talebin ayrıntısını görmek için numarasına (ör. **#1**) tıklayın.

### Talep detayı ve yorumlar

![Talep detayı](images/guide/05-request-detail.png)

Detay sayfasında talebin bilgileri, yorumlar ve **İşlem Geçmişi** (talebe kim, ne zaman, ne yaptı)
bulunur.

- **Yorum eklemek için** **Yeni yorum** alanına yazıp **Yorum Ekle**'ye basın. Teknisyen bir bildirim alır.
- **Kendi yorumunuzu silmek için** yorumun altındaki **Sil** düğmesine basın. Onay penceresinde
  **Tamam** derseniz yorum kalıcı olarak silinir.
- **Talep "Çözüldü" durumuna gelince** sayfada **Durum Değiştir** kutusu çıkar:
  - Sorun gerçekten çözüldüyse **Kapatıldı**'yı seçin.
  - Sorun devam ediyorsa **Yeniden Açıldı**'yı seçin.

## 4. Teknisyen: talepleri çözme

![Teknisyen dashboard'u](images/guide/08-dashboard-technician.png)

Dashboard'daki **Bana Atanan Talepler** tablosu, yöneticinin size atadığı talepleri gösterir.
Bir talebi açıp şu adımları izleyin:

1. **İşe başlayın:** **Durum Değiştir** kutusunda **Yeni durum** olarak **Devam Ediyor**'u seçip
   **Güncelle**'ye basın. Talep sahibi bildirim alır.
2. **Bilgi verin:** Çalışana yorum yazın.
   - Yalnızca teknisyen ve yöneticilerin görmesi gereken notlar için **Dahili not** kutusunu işaretleyin.
   - Dahili notlar sarı kenarlıkla ve 🔒 işaretiyle gösterilir. Çalışan bunları göremez.
3. **Çözümü yazın:** **Çözüm Notu Ekle** kutusuna ne yaptığınızı yazıp **Kaydet**'e basın.
4. **Talebi çözün:** Durumu **Çözüldü** yapın. Talebi kapatma ya da yeniden açma kararını genellikle talep
   sahibi verir.

Durumlar yalnızca belirli bir sırayla değişebilir; listede yalnızca geçilebilecek durumlar görünür.
Sıra için [Bölüm 8](#8-talep-durumları-ve-sla)'e bakın.

## 5. Yönetici: atama, raporlar ve denetim

### Teknisyen atama

![Kanban Board](images/guide/04-kanban.png)

1. **Kanban Board**'da yeni talepler **Açık** sütununda görünür. Bir karta tıklayın.
2. **Teknisyen Ata** kutusunda bir teknisyen seçip **Ata**'ya basın.
3. Teknisyen bir bildirim alır. Talep dashboard'daki **Tüm Talepler** tablosunda atanan kişiyle görünür.

Yöneticiler de teknisyenler gibi durum değiştirebilir, çözüm notu ekleyebilir ve her yorumu silebilir.

### Raporlar

![Raporlar](images/guide/09-reports.png)

Menüden **Raporlar**'a girin:

| Bölüm | Gösterdiği |
|---|---|
| Toplam Talep / Aktif WIP | Tüm talepler ve şu an üzerinde çalışılanlar |
| Ort. Cycle Time / Lead Time | İşe başlamadan çözüme / açılıştan çözüme geçen ortalama saat |
| SLA Uyumluluk / SLA İhlali | Süresinde çözülen talep oranı ve süresi aşılan talep sayısı |
| Durum / Öncelik / Kategori Dağılımı | Taleplerin dağılımı |
| Teknisyen İş Yükü | Her teknisyenin üzerindeki aktif talep sayısı |
| Kritik SLA İhlalleri | Süresi aşılmış kritik talepler; **Detay** ile açılır |

**Yükseltme Kontrolü Çalıştır** düğmesi şu taleplerin önceliğini bir seviye yükseltir
(Düşük → Orta → Yüksek → Kritik):

- SLA süresi aşılmış talepler
- risk altında olup henüz teknisyen atanmamış talepler

SLA durumları uygulama tarafından dakikada bir kendiliğinden güncellenir. Öncelik yükseltme ise
yalnızca bu düğmeyle çalışır.

### Denetim kayıtları

![Denetim kayıtları](images/guide/10-audit-log.png)

**Denetim Kayıtları** sayfası sistemdeki tüm işlemleri kayıt sırasıyla listeler; en yeni işlemler en
alttadır. Listelenen işlemler: oluşturma, durum değişikliği, atama, yorum, öncelik yükseltme. Bir kaydın **Varlık** sütunundaki
bağlantı ilgili talebi açar.

## 6. Bildirimler

![Bildirimler](images/guide/06-notifications.png)

Şu durumlarda uygulama içi bildirim alırsınız:

- talebinizin durumu değiştiğinde
- size bir talep atandığında
- talebe yorum eklendiğinde
- SLA süresi dolmak üzereyken ya da aşıldığında
- öncelik yükseltildiğinde

Okunmamış bildirimler mavi kenarlıkla ve **YENİ** etiketiyle gösterilir.

- **✓** tek bir bildirimi okundu yapar, **Tümünü Okundu İşaretle** hepsini.
- **✕** bildirimi siler (onay istenir).
- **Talep #N görüntüle** ilgili talebi açar.

**E-posta bildirimleri:** Bildirimlerin e-postanıza da gelmesi için bu sayfadaki ya da profilinizdeki
**Bildirim e-postası** alanına adresinizi yazıp kaydedin. E-posta, sistem yöneticisi e-posta gönderimini
açmışsa gönderilir.

## 7. Profil ve şifre

![Profil](images/guide/07-profile.png)

Menüde adınıza tıklayarak profilinizi açın.

- **Profil Bilgileri:** Ad soyadınızı değiştirebilirsiniz. Kullanıcı adı değiştirilemez.
- **Bildirim Tercihleri:** E-posta adresinizi girin ve **E-posta bildirimleri** anahtarıyla e-postaları
  açıp kapatın. Anahtar kapalıyken de uygulama içi bildirimler gelmeye devam eder. Adres boşsa anahtarın
  etkisi yoktur.
- **Şifre Değiştir:** Mevcut şifrenizi ve iki kez yeni şifrenizi girin.
  - Yeni şifre en az 8 karakter olmalı ve eskisinden farklı olmalı.
  - İki yeni şifre aynı değilse alanın altında hemen uyarı çıkar.

## 8. Talep durumları ve SLA

### Durumlar

```
Açık ──► Devam Ediyor ──► Çözüldü ──► Kapatıldı
                ▲              │
                │              ▼
                └──── Yeniden Açıldı
```

| Durum | Anlamı | Kim değiştirir |
|---|---|---|
| Açık | Talep oluşturuldu, henüz çalışılmıyor | — |
| Devam Ediyor | Teknisyen çalışıyor | Teknisyen / Yönetici |
| Çözüldü | Teknisyen çözdüğünü bildirdi | Teknisyen / Yönetici |
| Kapatıldı | Çözüm onaylandı (son durum) | Herkes (Çözüldü durumundan) |
| Yeniden Açıldı | Sorun devam ediyor, yeniden çalışılacak | Herkes (Çözüldü durumundan) |

### SLA (hizmet süresi)

Her talebin önceliğine göre bir **SLA son tarihi** vardır:

| Öncelik | Çözüm süresi |
|---|---|
| Kritik | 4 saat |
| Yüksek | 8 saat |
| Orta | 24 saat |
| Düşük | 72 saat |

| SLA durumu | Anlamı |
|---|---|
| Zamanında | Süre içinde |
| Risk Altında | SLA süresinin %75'i doldu |
| Süresi Aşıldı | Son tarih geçti; yönetici yükseltme kontrolünü çalıştırınca öncelik bir seviye artar |
| Karşılandı | Talep süresinde çözüldü |

## 9. Sık sorulan sorular

**"Bu sayfaya erişiminiz yok" uyarısı alıyorum.**
Raporlar ve Denetim Kayıtları yalnızca yöneticilere açıktır. Erişim gerekiyorsa yöneticinize başvurun.

**"Çok Fazla İstek" (429) hatası aldım.**
Kısa sürede çok fazla istek gönderildi. Bir dakika bekleyip tekrar deneyin.

**Durum listesinde istediğim durum yok.**
Durumlar yalnızca [Bölüm 8](#8-talep-durumları-ve-sla)'deki sırayla değişebilir. Örneğin "Açık" bir talep
doğrudan "Çözüldü" yapılamaz; önce "Devam Ediyor" olmalıdır. Çalışanlar yalnızca "Çözüldü" durumundaki
taleplerin durumunu değiştirebilir.

**Dahili notları neden göremiyorum?**
Dahili notlar yalnızca teknisyen ve yöneticilere görünür.

**Şifremi unuttum.**
Uygulamada şifre sıfırlama yoktur. Sistem yöneticinize başvurun.

**Hangi tarayıcıları kullanabilirim?**
Güncel Chrome, Edge, Firefox ve Safari (masaüstü ve mobil) test edilmiştir.
