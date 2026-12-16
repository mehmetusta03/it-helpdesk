# Durum Makinesi Diyagramı (State Machine Diagram)

## Servis Talebi Durum Geçişleri

```mermaid
stateDiagram-v2
    [*] --> OPEN : Talep oluşturuldu

    OPEN --> IN_PROGRESS : Teknisyen atandı
    OPEN --> CLOSED : İptal edildi (Yönetici)

    IN_PROGRESS --> RESOLVED : Teknisyen çözüm bildirdi
    IN_PROGRESS --> OPEN : Teknisyen atanması kaldırıldı

    RESOLVED --> CLOSED : Çalışan onayladı / otomatik kapandı
    RESOLVED --> REOPENED : Çalışan yeniden açtı

    REOPENED --> IN_PROGRESS : Teknisyen yeniden atandı

    CLOSED --> [*]

    state OPEN {
        direction LR
        [*] --> SLA_Hesaplandı
        SLA_Hesaplandı --> Bildirim_Gönderildi
    }

    state IN_PROGRESS {
        direction LR
        [*] --> Üzerinde_Çalışılıyor
        Üzerinde_Çalışılıyor --> SLA_Kontrolü
    }

    note right of OPEN
        SLA süresi başlar
        Önceliğe göre deadline:
        CRITICAL: 4 saat
        HIGH: 8 saat
        MEDIUM: 24 saat
        LOW: 72 saat
    end note

    note right of RESOLVED
        SLA durumu belirlenir:
        MET veya BREACHED
    end note
```

## SLA Durum Geçişleri

```mermaid
stateDiagram-v2
    [*] --> ON_TRACK : Talep oluşturuldu

    ON_TRACK --> AT_RISK : Deadline'a yaklaşıldı (%75)
    ON_TRACK --> MET : Zamanında çözüldü

    AT_RISK --> BREACHED : Deadline aşıldı
    AT_RISK --> MET : Son anda çözüldü

    BREACHED --> BREACHED : Çözüm bekleniyor
    
    MET --> [*]
    BREACHED --> [*] : Çözüldü (gecikmeli)

    note right of ON_TRACK
        Talep oluşturulduğunda
        başlangıç durumu
    end note

    note right of BREACHED
        Yöneticiye acil
        bildirim gönderilir
    end note
```

## Geçerli Durum Geçişleri Tablosu

| Mevcut Durum | Hedef Durum | Tetikleyen | Yetki |
|---|---|---|---|
| OPEN | IN_PROGRESS | Teknisyen ataması | MANAGER |
| OPEN | CLOSED | Talep iptali | MANAGER |
| IN_PROGRESS | RESOLVED | Çözüm bildirimi | TECHNICIAN |
| IN_PROGRESS | OPEN | Atama kaldırma | MANAGER |
| RESOLVED | CLOSED | Çözüm onayı | EMPLOYEE, MANAGER |
| RESOLVED | REOPENED | Yeniden açma | EMPLOYEE |
| REOPENED | IN_PROGRESS | Teknisyen yeniden ataması | MANAGER |
