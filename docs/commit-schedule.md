# Commit Takvimi - IT Help Desk Projesi

**Jira Board:** https://mehmetustasb.atlassian.net
**GitHub Repo:** https://github.com/mehmetusta03/it-helpdesk

## Haftalık Commit Planı

Ekip olarak haftada **3-4 gün** düzenli commit atılacaktır.

| Gün | Sorumlu(lar) | Odak Alanı |
|-----|-------------|------------|
| **Pazartesi** | Mehmet Usta, Utku Yüksel | Backend geliştirme, yeni özellik, test yazımı |
| **Salı** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | Frontend UI, DevOps, CI/CD |
| **Çarşamba** | Mehmet Usta, Utku Yüksel | Bug fix, refactoring, code review |
| **Perşembe** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | CSS, responsive, dokümantasyon |
| **Cuma** | Mehmet Usta, Utku Yüksel | Entegrasyon, sprint review |
| **Cumartesi** | Burakhan Gültoplar, Ruhi Ensar Baştopçu | Code review, Jira güncelleme |
| **Pazar** | Mehmet Usta (opsiyonel) | Haftalık özet, Jira board review |

## Commit Mesajı Formatı

```
<tip>(<alan>): <kısa açıklama>

<detaylı açıklama (opsiyonel)>

Jira: ITHD-<kart numarası>
```

### Tip Örnekleri
- `feat`: Yeni özellik
- `fix`: Hata düzeltme
- `test`: Test ekleme/düzenleme
- `docs`: Dokümantasyon
- `refactor`: Kod yeniden düzenleme
- `style`: UI/CSS değişiklikleri
- `ci`: CI/CD pipeline değişiklikleri
- `chore`: Genel bakım işleri

### Örnek Commit Mesajları
```
feat(audit): add audit log tracking for all state changes

Jira: ITHD-15
```
```
test(escalation): add priority escalation unit tests

Jira: ITHD-17
```
```
style(dashboard): improve KPI cards responsive layout

Jira: ITHD-18
```

## Branch Stratejisi

- `main` — production-ready kod
- `feature/<özellik-adı>` — yeni özellik branch'leri
- `bugfix/<hata-adı>` — hata düzeltme branch'leri
- `docs/<konu>` — dokümantasyon branch'leri

## Haftalık Sprint Döngüsü

1. **Pazartesi:** Sprint başlangıcı, Jira kartları güncelleme, geliştirmeye başlama
2. **Çarşamba:** Mid-week check, code review, bug fix
3. **Cuma:** Sprint kapanış, merge, entegrasyon testi
4. **Hafta sonu:** Retrospektif, sonraki hafta planlaması
