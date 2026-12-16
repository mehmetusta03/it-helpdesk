# Use Case Diyagramı

## IT Help Desk — Kullanım Senaryoları

```mermaid
graph LR
    subgraph Aktörler
        E((Employee))
        T((Technician))
        M((Manager))
    end

    subgraph "IT Help Desk Sistemi"
        UC1[Sisteme Giriş Yap]
        UC2[Kayıt Ol]
        UC3[Talep Oluştur]
        UC4[Taleplerimi Görüntüle]
        UC5[Talep Detayını Gör]
        UC6[Yorum Ekle]
        UC7[Bildirim Görüntüle]
        UC8[Bildirim Okundu İşaretle]
        UC9[Durum Değiştir]
        UC10[Çözüm Notu Ekle]
        UC11[Dahili Not Ekle]
        UC12[Teknisyen Ata]
        UC13[Kanban Panosu Görüntüle]
        UC14[Raporları Görüntüle]
        UC15[Audit Log Görüntüle]
        UC16[Eskalasyon Çalıştır]
    end

    E --- UC1
    E --- UC2
    E --- UC3
    E --- UC4
    E --- UC5
    E --- UC6
    E --- UC7
    E --- UC8
    E --- UC13

    T --- UC1
    T --- UC4
    T --- UC5
    T --- UC6
    T --- UC7
    T --- UC8
    T --- UC9
    T --- UC10
    T --- UC11
    T --- UC13

    M --- UC1
    M --- UC5
    M --- UC6
    M --- UC7
    M --- UC8
    M --- UC9
    M --- UC11
    M --- UC12
    M --- UC13
    M --- UC14
    M --- UC15
    M --- UC16
```

## Use Case Açıklamaları

| Use Case | Aktörler | Açıklama |
|----------|----------|----------|
| UC1 — Sisteme Giriş Yap | Tümü | Kullanıcı adı ve şifre ile form-based giriş |
| UC2 — Kayıt Ol | Employee | Yeni kullanıcı hesabı oluşturma |
| UC3 — Talep Oluştur | Employee | Kategori, öncelik ve açıklama ile IT destek talebi açma |
| UC4 — Taleplerimi Görüntüle | Employee, Technician | Kendi taleplerini / atanmış talepleri listeleme |
| UC5 — Talep Detayını Gör | Tümü | Talep bilgileri, durum, SLA, yorumlar ve audit log görüntüleme |
| UC6 — Yorum Ekle | Tümü | Talep detayına genel yorum ekleme |
| UC7 — Bildirim Görüntüle | Tümü | Uygulama içi bildirimleri listeleme |
| UC8 — Bildirim Okundu İşaretle | Tümü | Tek veya toplu okundu işaretleme |
| UC9 — Durum Değiştir | Technician, Manager | Talep durumunu state machine kurallarına göre değiştirme |
| UC10 — Çözüm Notu Ekle | Technician | RESOLVED durumuna geçerken çözüm açıklaması ekleme |
| UC11 — Dahili Not Ekle | Technician, Manager | Sadece yetkili rollerin görebildiği internal note ekleme |
| UC12 — Teknisyen Ata | Manager | Talebe teknisyen atama veya yeniden atama |
| UC13 — Kanban Panosu | Tümü | Talepleri durum sütunlarına göre pano görünümünde izleme |
| UC14 — Raporları Görüntüle | Manager | KPI kartları, cycle time, SLA uyum oranı, iş yükü |
| UC15 — Audit Log Görüntüle | Manager | Tüm durum değişiklikleri ve önemli işlemlerin kaydını görme |
| UC16 — Eskalasyon Çalıştır | Manager | SLA durumuna göre otomatik öncelik yükseltme tetikleme |
