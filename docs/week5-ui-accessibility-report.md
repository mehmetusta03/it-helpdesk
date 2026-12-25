# Hafta 5 — UI/UX, Erişilebilirlik ve Cross-Browser Test Raporu

**Hazırlayan:** Burakhan Gültoplar (Frontend / UI-UX)
**Tarih:** 25 Aralık 2026
**Branch:** `feature/week5-ui-accessibility`

Bu rapor Hafta 5'in üç görevini kapsar: UI/UX son düzenlemeler, erişilebilirlik kontrolü ve
cross-browser test. Hedef standart **WCAG 2.1 AA**.

---

## 1. UI/UX son düzenlemeler

| Sorun (önce) | Düzeltme (sonra) |
|---|---|
| **Çıkış bağlantısı çalışmıyordu.** Menüdeki `<a href="/logout">` bir `GET` isteği gönderiyordu. CSRF açıkken Spring Security çıkışı yalnızca `POST` ile kabul ediyor. Sonuç **404** sayfasıydı ve oturum açık kalıyordu (curl ile doğrulandı). | Çıkış artık CSRF token'ı taşıyan bir `POST` formu. |
| Her sayfada farklı bir menü vardı. Talep formu ve talep detayında bildirim ya da kullanıcı bilgisi yoktu. Raporlar ve denetim sayfalarında "Yeni Talep" yoktu. | Tek bir ortak menü var: `fragments/layout.html`. Veriyi `NavigationModelAdvice` sağlıyor. Okunmamış bildirim sayısı artık her sayfada görünüyor. |
| Teknisyen ve yönetici dashboard'da yalnızca kanban'ı görüyordu. `assignedRequests` ve `allRequests` hesaplanıyordu ama sayfada gösterilmiyordu. Sayfalama arayüzü yoktu. | Role göre talep tablosu eklendi ("Taleplerim", "Bana Atanan Talepler", "Tüm Talepler") ve "Önceki / Sonraki" sayfalaması geldi. |
| Boş kanban sütunları boş bir kutu olarak görünüyordu. | "Açık talep yok" gibi boş durum mesajları eklendi. |
| Yorum ve bildirim tek tıkla, onaysız siliniyordu. | Silmeden önce onay penceresi açılıyor (`data-confirm`, `static/js/app.js`). |
| Forma iki kez tıklayınca yorum iki kez eklenebiliyordu. | Form gönderilince düğme kilitleniyor. Safari/Firefox'ta geri tuşu (bfcache) için kilit kaldırılıyor. |
| Talep açıklaması veritabanında `VARCHAR(255)` ama formda bir sınır yoktu. | `maxlength="255"` ve yardım metni eklendi. |
| Oturum süresi dolunca `/login?expired` sayfasında hiçbir mesaj görünmüyordu. | "Oturumunuz sona erdi" mesajı eklendi. |
| Kayıt formu şifre için en az 6 karakter istiyordu, profilde ise 8. | İki formda da en az 8 karakter. |
| Talep detayında kanban'a dönüş yolu yoktu. | Breadcrumb eklendi (Kanban Board / Talep #N). |
| Sayfalarda çok sayıda satır içi `style` vardı. | Hepsi CSS sınıflarına taşındı. Grafik genişliği dışında satır içi stil kalmadı. |

## 2. Erişilebilirlik kontrolü

### Yöntem

1. Şablonlar elle WCAG 2.1 AA'ya göre incelendi.
2. Renk kontrastları hesaplandı (eşik: metin için 4.5:1, arayüz kenarlıkları için 3:1).
3. Otomatik tarama için **axe-core 4.14** kullanıldı (`wcag2a`, `wcag2aa`, `wcag21a`, `wcag21aa` kuralları). Tarama 11 sayfada ve 5 tarayıcı profilinde çalıştırıldı.
4. MockMvc ile kalıcı regresyon testi yazıldı: `UiAccessibilityTest`.

### Bulgular ve düzeltmeler

| WCAG | Bulgu | Düzeltme |
|---|---|---|
| 1.4.3 Kontrast | Kontrastı yetersiz renkler: `badge-medium` 2.84:1, `badge-low` 3.15, `badge-high` 3.35, yeşil buton 3.30, turuncu buton 3.19, zaman damgası `#9ca3af` 2.54, kırmızı "YENİ" 3.76, kanban sütun başlığı 4.39. | Hepsi 4.5:1'in üstüne çıkarıldı. Örnekler: `badge-medium` 6.62, buton yeşili 5.02, turuncu 5.02. |
| 1.4.3 Kontrast | axe, menüdeki rol etiketinde ve Çıkış düğmesinde yarı saydam beyaz zemin üstünde beyaz metin buldu. | Zemin `#1d4ed8` yapıldı (6.7:1). |
| 1.4.11 Arayüz kontrastı | Form kenarlıkları 1.47:1, toggle kapalı durumu 1.47:1. | Kenarlık `#8a94a3` (3.07:1), toggle `#6b7280` (4.83:1). |
| 3.1.1 Sayfa dili | `reports.html` ve `audit-log.html` sayfalarında `lang` yoktu. | Tüm sayfalara `lang="tr"` eklendi. |
| 2.4.1 Blokları atlama | "İçeriğe geç" bağlantısı yoktu. | Skip link ve `<main id="main">` eklendi. |
| 1.3.1 Yapı | Sayfalarda `<h1>` yoktu (marka `<h1>` olarak kullanılıyordu) ve başlık seviyeleri atlanıyordu. | Her sayfada tek bir `<h1>` var, bölümler `<h2>`. Talep bilgileri `<dl>` ile, yorumlar ve bildirimler liste olarak işaretlendi. |
| 1.3.1 / 4.1.2 Etiketler | Talep detayındaki durum ve teknisyen seçimi, çözüm notu ve yorum alanlarında `<label>` yoktu. | Tüm form alanlarına etiket eklendi. |
| 4.1.2 Ad | Dashboard'daki 🔔 bağlantısının ve bildirimlerdeki ✓ / ✕ düğmelerinin erişilebilir adı yoktu. | Görünür metin ve `aria-label` eklendi, ör. "Sil: Yeni yorum". |
| 1.1.1 Metin dışı içerik | Emojiler (🎫 📊 💬 🔒) ekran okuyucuda yüksek sesle okunuyordu. | `aria-hidden="true"` eklendi. |
| 2.4.7 Odak görünürlüğü | Odak halkası tutarsızdı. | Tüm öğelerde `:focus-visible` ile belirgin halka var. |
| 4.1.3 Durum mesajları | Başarı ve hata mesajları duyurulmuyordu. | `role="status"` ve `role="alert"` eklendi. |
| 1.3.1 | Grafik çubukları yalnızca görseldi. | Ekran okuyucu için "OPEN: 3 talep" gibi metin eklendi. |
| 2.3.3 Hareket | KPI animasyonları ve geçişler kapatılamıyordu. | `prefers-reduced-motion` ile kapanıyor. |
| 1.3.5 Girdi amacı | Giriş ve kayıt alanlarında `autocomplete` yoktu. | `username`, `current-password`, `new-password`, `name` ve `email` eklendi. |
| 2.4.4 Bağlantı amacı | Tablolarda yalnızca "1" ve "Detay" yazan bağlantılar vardı. | `aria-label="Talep 1 detayı"` eklendi. |

## 3. Cross-browser test

### Ortam

- Uygulama: `docker compose -p helpdesk-uitest up -d --build` (PostgreSQL 16 ve demo kullanıcıları).
- Test aracı: **Playwright 1.66.1**, resmi `mcr.microsoft.com/playwright:v1.66.1-noble` imajı.

| Profil | Motor | Cihaz |
|---|---|---|
| `chromium` | Chromium (Chrome / Edge) | Masaüstü 1280×720 |
| `firefox` | Gecko | Masaüstü 1280×720 |
| `webkit` | WebKit (Safari) | Masaüstü 1280×720 |
| `mobile-chrome` | Chromium | Pixel 7 (dokunmatik, 412 px) |
| `mobile-safari` | WebKit | iPhone 14 (dokunmatik, 390 px) |

### Test kapsamı (`ui-tests/`)

- **`pages.spec.ts`:** 2 herkese açık sayfa ve 3 rolde 9 oturumlu sayfa test ediliyor. Her sayfada başlık ve menü kontrol ediliyor, axe taraması yapılıyor, yatay taşma (mobilde yana kaydırma) ve konsol hatası olup olmadığına bakılıyor. Her sayfanın tam ekran görüntüsü alınıyor.
- **`flows.spec.ts`:**
  - Klavyeyle skip link kullanımı
  - Çıkış
  - Talep oluşturma, yorum ekleme ve onaylı silme (onay hem reddedilip hem kabul ediliyor)
  - Profildeki e-posta anahtarı ve şifre eşleşme uyarısı
  - Rol bazlı menü

### Çalıştırma

```bash
docker compose -p helpdesk-uitest up -d --build --wait
docker run --rm --network container:helpdesk-app -e BASE_URL=http://localhost:8080 \
  -v "$PWD/ui-tests:/work" -w /work --ipc=host \
  mcr.microsoft.com/playwright:v1.66.1-noble sh -c "npm ci && npx playwright test"
docker compose -p helpdesk-uitest down -v
```

> Uygulamaya `localhost` üzerinden erişilmelidir. Güncel Chrome ve Firefox, `http://app:8080`
> gibi adresleri otomatik olarak HTTPS'e yükseltiyor. Uygulama yalnızca HTTP sunduğu için bu
> durumda `ERR_SSL_PROTOCOL_ERROR` hatası alınıyor.

### Sonuçlar

**Son çalıştırma: 78 test geçti, 0 başarısız, 2 atlandı.** Atlanan 2 test, mobil profillerdeki klavye testi (fiziksel klavye yok).

| Profil | Test | Geçti | Atlandı | axe ihlali | Yatay taşma | Konsol hatası |
|---|---|---|---|---|---|---|
| chromium | 16 | 16 | 0 | 0 | yok | yok |
| firefox | 16 | 16 | 0 | 0 | yok | yok |
| webkit | 16 | 16 | 0 | 0 | yok | yok |
| mobile-chrome | 16 | 15 | 1 | 0 | yok | yok |
| mobile-safari | 16 | 15 | 1 | 0 | yok | yok |

Testler, düzeltmelerden önce şu sorunları yakaladı:

1. Rol etiketi ve Çıkış düğmesinde kontrast hatası (tüm tarayıcılar). Renkler düzeltildi.
2. Raporlar tablosundaki "Detay" bağlantısının erişilebilir adı görünür metniyle uyuşmuyordu (WCAG 2.5.3). Görünür metin ad içinde kalacak şekilde ekran okuyucu metni eklendi.
3. Raporlar sayfası mobilde 46 px yatay taşıyordu (Pixel 7 ve iPhone 14). Sebep, tablo içindeki gizli ekran okuyucu metniydi (`position: absolute`). `.table-wrapper` öğesine `position: relative` verildi.

Ayrıca Maven test paketi de geçiyor: 173 test, 0 hata. Buna 8 yeni `UiAccessibilityTest` testi dahil.

### Tarayıcıya özel önlemler (CSS/JS)

- `select` görünümü Safari ve Firefox'ta farklıydı. `appearance: none` ve özel bir ok ikonuyla eşitlendi.
- Form alanları 16 px yapıldı. Daha küçük yazı, iOS Safari'de alana odaklanınca sayfayı yakınlaştırıyor.
- Safari ve Firefox geri tuşunda sayfayı önbellekten (bfcache) açıyor. Gönderimden sonra kilitlenen düğmeler `pageshow` olayında yeniden etkinleştiriliyor.
- `button`, `input`, `select` ve `textarea` öğeleri Safari'de yazı tipini kendiliğinden devralmıyor. `font: inherit` eklendi.
- Grid sütunları `minmax(0, 1fr)` yapıldı. Böylece uzun metinler Firefox ve Safari'de sütunu taşırmıyor.
- `app.js` dosyası ES5 sözdizimiyle yazıldı, derleme veya polyfill gerektirmiyor.

## 4. Ekip için notlar (bu branch'te düzeltilmedi)

- **RateLimitFilter** istemci IP'sini doğrudan `X-Forwarded-For` başlığından okuyor. İstemci bu başlığı her istekte değiştirerek sınırı aşabilir. Ayrıca CSS ve JS istekleri de sınıra sayılıyor: bir sayfa en az 3 istek olduğu için kullanıcı dakikada yaklaşık 33 sayfa açınca 429 hatası alıyor. Bu Hafta 5 güvenlik görevinin kapsamında. Başlığa yalnızca güvenilen bir proxy'den geldiğinde güvenilmesi ve `/css/**` ile `/js/**` yollarının sınır dışı tutulması önerilir.
- Enum değerleri (OPEN, IN_PROGRESS, CRITICAL…) arayüzde İngilizce gösteriliyor. Türkçe etiketler Hafta 6'daki "Final UI polish" görevine bırakıldı.
