# Hafta 6 — Final UI Polish, Sunum ve Kullanıcı Rehberi

**Hazırlayan:** Burakhan Gültoplar (Frontend / UI-UX)
**Tarih:** 28 Aralık 2026
**Branch:** `feature/week6-final-ui`

Bu not Hafta 6'nın üç görevini kapsar: final UI polish, sunum slaytları hazırlığı ve kullanıcı rehberi.

---

## 1. Final UI polish

### Türkçe etiketler
Hafta 5 raporunda açık kalan madde: arayüzde enum adları (OPEN, IN_PROGRESS, CRITICAL…) İngilizce görünüyordu.

- `src/main/resources/messages.properties`: Priority, RequestStatus, SlaStatus, RequestCategory, Role,
  NotificationType ve AuditAction değerlerinin Türkçe karşılıkları (`enum.<Enum>.<DEĞER>`).
- `web/UiLabels` + `web/UiLabelsAdvice`: Her sayfaya `ui` model özelliği eklenir. Şablonlar
  `${ui.label(req.priority)}` ile etiketi, `${ui.value(log.oldValue)}` ile işlem geçmişindeki eski/yeni değeri gösterir.
  Tanımsız bir değer adıyla, boş değer `-` olarak görünür.
- Formlar (yeni talep, kayıt) **değer olarak hâlâ enum adını** gönderir; yalnızca görünen metin Türkçedir.
- İşlem geçmişi rozetleri `data-action` özelliğinde enum kodunu korur.
- Bildirim metinleri de Türkçe: "Talep durumu Açık → Devam Ediyor olarak güncellendi.", "Öncelik: Yüksek".
  `NotificationService`, `UiLabels.defaults()` ile aynı `messages.properties` dosyasını okur.
  Veritabanındaki eski bildirimler değişmez.

Etiketler şu sayfalarda: dashboard, Kanban, talep listesi, talep detayı, menüdeki rol rozeti, profil,
bildirimler, yeni talep, kayıt, raporlar ve işlem geçmişi.

### Diğer düzenlemeler
- **Hata sayfaları:** `templates/error/404.html`, `403.html` ve `error.html`. Giriş sayfasıyla aynı kart
  düzeninde; Dashboard ve Kanban'a dönüş butonları var. Bilinmeyen bir adres artık düz metin yerine
  bu 404 sayfasını gösterir (`GlobalExceptionHandler.handleNotFound`, durum kodu yine 404).
- **Talep detayı:** Çözülmemiş talepte çalışan tek sütunlu, daha dar bir görünüm görür (sağ sütunda
  çalışanın kullanabileceği bir işlem yoktu). "SLA Deadline" başlığı "SLA Son Tarihi" oldu.
- **Raporlar:** Durum dağılımında Yeniden Açıldı çubuğu kendi rengini aldı (`#6d28d9`); sabit
  CRITICAL/BREACHED metinleri Kritik/Süresi Aşıldı oldu.
- **Mobil menü (≤768px):** Menü tek satırda, yatay kaydırılır; birkaç satıra yayılıp içeriği aşağı itmez.

### Testler
- `web/UiLabelsTest`: Çeviriler, her enum değerinin bir etiketi olması, metin olarak saklanan değerler,
  işlem geçmişi değerleri ve `UiLabels.defaults()`.
- `controller/FinalUiPolishTest`: Detay, Kanban, dashboard ve raporlarda Türkçe etiketler; formların
  enum değerlerini koruması; bilinmeyen adreste 404 sayfası.
- `service/NotificationServiceTest.notificationTexts_shouldUseTurkishLabels`.

## 2. Sunum slaytları

Mehmet'in `docs/presentation-outline.md` taslağına göre 15 slaytlık deste hazırlandı (kapak, tanıtım,
ekip ve teknoloji, mimari, yaşam döngüsü ve SLA, 5 demo slaytı, kalite, CI/CD, Kanban, kurulum, sonuç).
Her slaytta konuşmacı notu var. Demo slaytları bu branch'teki ekran görüntülerini kullanır.

Sunumdan önce doldurulacak: Kanban slaytındaki **[Hafta 6 sonu Jira rakamları]** satırı. Slaytta
Hafta 4 sprint raporundaki rakamlar (29 kart, %62 Done) ve WIP limitleri var.

## 3. Kullanıcı rehberi

`docs/user-guide.md`: Çalışan, teknisyen ve yönetici için Türkçe rehber (giriş ve hesap, ekranın
tanıtımı, talep açma ve takip, teknisyen ve yönetici işlemleri, bildirimler, profil, durumlar ve SLA,
sık sorulan sorular).
Ekran görüntüleri `docs/images/guide/` klasöründe.

Ekran görüntüleri elle değil, `ui-tests/tests/capture.spec.ts` ile alınır. Script arayüzden 5 örnek
talep açar, teknisyen atar, yorum ve dahili not ekler, birini çözer ve 12 görüntü kaydeder.
Normal test çalıştırmasında atlanır; yeniden almak için boş bir veritabanıyla:

```bash
docker compose up -d --build --wait
cd ui-tests
docker run --rm --network container:helpdesk-app -e BASE_URL=http://localhost:8080 -e CAPTURE=1 \
  -v "$(cd .. && pwd):/repo" -w /repo/ui-tests mcr.microsoft.com/playwright:v1.66.1-noble \
  npx playwright test capture --project=chromium
```

## 4. Doğrulama

| Kontrol | Sonuç |
|---------|-------|
| `mvn clean test` | 198 test, 0 hata (JaCoCo: satır %93,6, dal %81,9) |
| Playwright, 5 profil (chromium, firefox, webkit, mobile-chrome, mobile-safari) | 85 test: 78 geçti, 7 atlandı (5 ekran görüntüsü, 2 mobilde klavye testi), 0 hata |

## 5. Ekip için notlar

- **RateLimitFilter** hâlâ `X-Forwarded-For` başlığına doğrudan güveniyor (Hafta 5 raporu, bölüm 4).
  Bu branch'te değiştirilmedi.
