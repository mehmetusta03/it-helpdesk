# Jira Sprint Raporu — Hafta 3 (9 - 15 Aralık 2026)

**Proje:** IT Help Desk (Jira anahtarı: KAN)
**Board:** https://mehmetustasb.atlassian.net
**Rapor tarihi:** 11 Aralık 2026 (board durumu 22:56'daki görüntüye göre)
**Hazırlayan:** Ruhi Ensar Baştopçu (Jira takibi ve raporlama)

> Bu rapor Jira board'ının ekran görüntüsünden ve `docs/jira-import.csv` dosyasından hazırlanmıştır.
> Jira'dan alınmayan veriler (kart başına süre, hız, burndown) bu raporda yer almaz.

---

## 1. Board Özeti

| Sütun | Kart sayısı |
|---|---|
| To Do | 13 |
| In Progress | 0 |
| In Review | 0 |
| Done | 16 |
| **Toplam** | **29** |

- **Tamamlanma oranı:** 16 / 29 kart, yaklaşık **%55** (Hafta 1-3'ün kartlarının tamamı Done).
- **WIP:** Rapor anında In Progress ve In Review sütunları boş (0 kart).
- Kalan 13 kart Hafta 4, 5 ve 6'ya aittir ve henüz başlanmamıştır.

## 2. Hafta 3 Kartları

| Kart | Başlık | Tür | Durum |
|---|---|---|---|
| KAN-15 | AuditLog modeli ve servisi | Task | Done |
| KAN-16 | ReportingService (Kanban flow metrikleri) | Story | Done |
| KAN-17 | EscalationService (Change Challenge) | Story | Done |
| KAN-18 | Manager raporlama dashboard'u | Story | Done |
| KAN-19 | Hafta 3 testleri (25 yeni test) | Task | Done |

**Hafta 3 sonucu:** 5 karttan 5'i tamamlandı (%100).

## 3. Haftalara Göre İlerleme

| Hafta | Kart sayısı | Done | To Do |
|---|---|---|---|
| Hafta 1 | 6 | 6 | 0 |
| Hafta 2 | 5 | 5 | 0 |
| Hafta 3 | 5 | 5 | 0 |
| Hafta 4 | 4 | 0 | 4 |
| Hafta 5 | 5 | 0 | 5 |
| Hafta 6 | 4 | 0 | 4 |
| **Toplam** | **29** | **16** | **13** |

## 4. Test Durumu
- Jira kartı KAN-19, Hafta 3 sonunda toplam 68 test bildiriyor.
- 10 Aralık tarihli commit'ler (`mvn -B clean verify`) 70 testin geçtiğini bildiriyor.
- Kod kapsama hedefi %80+ (KAN-28, Hafta 5), mevcut kapsama bu raporda ölçülmemiştir.

## 5. Gözlemler ve Riskler
1. **Jira anahtarı:** Board anahtarı `KAN`, ancak `docs/commit-schedule.md` dosyası `ITHD-` kullanmayı
   söylüyor. Commit mesajlarında hangisinin kullanılacağı netleştirilmeli.
2. **Kart atamaları:** Board görüntüsünde atanan kişi bilgisi okunamıyor. Sorumluluk dağılımının
   Jira'da güncel olduğu kontrol edilmeli (contributor dosyalarında Jira alanları hâlâ boş).
3. **Kod incelemesinde bulunan güvenlik ve kalite konuları** SRS taslağı (`docs/SRS.md`, bölüm 7)
   içinde listelenmiştir: kayıtta rol seçimi, talep detayı erişim kontrolü, `data.sql` yüklenmesi.
4. **Son haftaların yoğunluğu:** Hafta 6'da 4 kart (final bug fix, deployment rehberi, sunum, final SRS)
   birikmiştir. Deployment rehberi ve SRS için bu hafta başlanan taslaklar yükü azaltmaktadır.

## 6. Hafta 4 Planı (16 - 22 Aralık)
Planlanan kartlar:
- In-app bildirim sistemi
- E-posta bildirim entegrasyonu
- Yorum/not sistemi
- Kullanıcı profil yönetimi

DevOps tarafında: CI pipeline iyileştirmeleri, otomatik deployment script'i, veritabanı migration yönetimi.
