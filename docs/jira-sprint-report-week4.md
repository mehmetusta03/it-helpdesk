# Jira Sprint Raporu — Hafta 4 (16 - 22 Aralık 2026)

**Proje:** IT Help Desk (Jira anahtarı: KAN)
**Board:** https://mehmetustasb.atlassian.net
**Rapor tarihi:** 17 Aralık 2026 (board durumu 21:22'deki görüntülere göre)
**Hazırlayan:** Ruhi Ensar Baştopçu (Jira takibi ve raporlama)

> Bu rapor Jira board'ının iki ekran görüntüsünden ve `main` dalının git geçmişinden hazırlanmıştır.
> Done sütunundaki kartların hepsi görüntülerde görünmemektedir; görünmeyen kartlar aşağıda belirtilmiştir.
> Jira'dan alınmayan veriler (kart başına süre, hız, burndown) bu raporda yer almaz.

---

## 1. Board Özeti

| Sütun | Kart sayısı |
|---|---|
| To Do | 9 |
| In Progress | 2 |
| In Review | 0 |
| Done | 18 |
| **Toplam** | **29** |

- **Tamamlanma oranı:** 18 / 29 kart, yaklaşık **%62** (Hafta 3 sonunda %55 idi).
- **WIP:** In Progress sütununda 2 kart var (KAN-23, KAN-21), In Review boş.
- To Do sütunundaki 9 kartın tamamı Hafta 5 ve Hafta 6'ya aittir.

## 2. Hafta 4 Kartları

| Kart | Başlık | Atanan | Board durumu | Git durumu (`main`) |
|---|---|---|---|---|
| KAN-20 | In-app bildirim sistemi | MU | Done (*) | Birleştirildi (14 Aralık, `dfda6c0`) |
| KAN-21 | E-posta bildirim entegrasyonu | UY | In Progress | Birleştirildi (16 Aralık, `5da89c5` ve devamı) |
| KAN-22 | Yorum/not sistemi | MU (*) | Done | Birleştirildi (14 Aralık, `dfda6c0`) |
| KAN-23 | Kullanıcı profil yönetimi | BG | In Progress | Birleştirildi (16 Aralık, PR #1) |

(*) KAN-20 kartı Done sütununda görüntüde görünmüyor. Toplam 29 kartın 9'u To Do (hepsi Hafta 5-6),
2'si In Progress olduğundan, Done'daki 18 kartın 16'sı Hafta 1-3 kartları, kalan 2'si KAN-20 ve KAN-22'dir.
KAN-22 kartı görüntünün altında kısmen görünüyor; kart numarası ve atanan kişi tam okunamıyor,
numara ve atama `docs/contributors/mehmet-usta.md` dosyasından alınmıştır.

**Hafta 4 sonucu (board'a göre):** 4 karttan 2'si Done, 2'si In Progress. Git geçmişine göre ise
4 kartın kodu da `main` dalında.

### Hafta 4'te birleştirilen işler
- **KAN-20 / KAN-22** (Mehmet Usta, `dfda6c0`): In-app bildirimler ve yorum/dahili not sistemi.
- **KAN-21** (Utku Yüksel, 16 Aralık): SLA geçişleri ve eskalasyonlar için teknisyen bildirimleri,
  kullanıcının e-posta tercihini yönetmesi, transaction commit sonrası Spring Mail gönderimi,
  ilgili testler ve SMTP kurulum dokümantasyonu.
- **KAN-23** (Burakhan Gültoplar, PR #1): Profil sayfası, şifre değiştirme, e-posta bildirimi tercihi ve testleri.

## 3. DevOps ve Dokümantasyon (Ruhi Ensar Baştopçu, 17 Aralık)

Bu işlerin Jira'da ayrı kartı yoktur (board'daki 29 kartın içinde değildir).

| Commit | İş |
|---|---|
| `daa5f2d` | Flyway migration'ları: V1 şema, V1_1 demo kullanıcı seed'i, `ddl-auto=validate`, `data.sql` kaldırıldı, testler aynı migration'ları H2 üzerinde çalıştırıyor |
| `988c962` | CI pipeline: test ve JaCoCo kapsama özeti, rapor ve JAR artifact'ları, Docker build kontrolü job'ı |
| `b7e02f7` | Production compose override (`docker-compose.prod.yml`) ve uygulama healthcheck'i |
| `b13a1f0` | Tek komutla deployment script'leri (`scripts/deploy.sh`, `scripts/deploy.ps1`) |
| `2b65614` | Deployment rehberi: script'ler, production ayarları, mail ortam değişkenleri |
| `322f5bb` | SRS v0.3: e-posta bildirimleri, profil ve çözülen bulgular |

## 4. Haftalara Göre İlerleme

| Hafta | Kart sayısı | Done | In Progress | To Do |
|---|---|---|---|---|
| Hafta 1 | 6 | 6 | 0 | 0 |
| Hafta 2 | 5 | 5 | 0 | 0 |
| Hafta 3 | 5 | 5 | 0 | 0 |
| Hafta 4 | 4 | 2 | 2 | 0 |
| Hafta 5 | 5 | 0 | 0 | 5 |
| Hafta 6 | 4 | 0 | 0 | 4 |
| **Toplam** | **29** | **18** | **2** | **9** |

Hafta 1-3 satırları Hafta 3 raporundan alınmıştır; bu kartların hepsi bu görüntülerde görünmemektedir.

## 5. Test Durumu
- `src/test` altında 17 Aralık itibarıyla 111 adet `@Test` metodu bulunuyor (Hafta 3 sonunda 70 test geçiyordu).
- Bu rapor için testler çalıştırılmamıştır; geçme durumu CI sonuçlarından kontrol edilmelidir.
- Kod kapsama artık CI job özetinde raporlanıyor (`988c962`); %80+ hedefi (KAN-28, Hafta 5) için
  güncel kapsama değeri bu raporda ölçülmemiştir.

## 6. Gözlemler ve Riskler
1. **Board ile kod uyumsuzluğu:** KAN-21 ve KAN-23'ün kodu `main` dalında birleştirilmiş, ancak kartlar
   hâlâ In Progress. Sahipleri (UY, BG) kartları Done'a taşımalı ya da kalan iş varsa kartta belirtmeli.
2. **DevOps işlerinin Jira'da kartı yok:** Flyway, CI iyileştirmeleri ve deployment script'leri board'da
   takip edilmiyor. İstenirse Hafta 4 için ayrı kartlar açılabilir.
3. **Veritabanı değişikliği:** `ddl-auto=validate` ile şema artık sadece Flyway migration'larıyla değişiyor.
   Bundan sonra entity değişikliği yapan herkesin yeni bir migration dosyası (V2, V3 ...) eklemesi gerekiyor.
4. **Hafta 5 ve 6 yükü:** To Do'da kalan 9 kartın 5'i Hafta 5'e (pagination, güvenlik, entegrasyon testleri,
   API dokümantasyonu, kapsama), 4'ü Hafta 6'ya aittir.

## 7. Hafta 5 Planı (23 - 29 Aralık)
Board'daki Hafta 5 kartları:
- KAN-24 Pagination ve caching (BG)
- KAN-25 Güvenlik sıkılaştırma (CSRF, XSS, rate limiting) (MU)
- KAN-26 Entegrasyon testleri (UY)
- KAN-27 API dokümantasyonu (Swagger/OpenAPI) (EB)
- KAN-28 Kod kapsama hedefi %80+ (UY)
