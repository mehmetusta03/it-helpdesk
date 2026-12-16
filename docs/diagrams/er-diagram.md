# ER Diyagramı (Entity-Relationship Diagram)

## Veritabanı Varlık-İlişki Modeli

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK "Benzersiz kullanıcı adı"
        varchar password "BCrypt hash"
        varchar full_name
        varchar role "EMPLOYEE | TECHNICIAN | MANAGER"
    }

    SERVICE_REQUESTS {
        bigint id PK
        varchar category "HARDWARE | SOFTWARE | ACCESS | NETWORK"
        text description
        varchar status "OPEN | IN_PROGRESS | RESOLVED | CLOSED | REOPENED"
        varchar priority "LOW | MEDIUM | HIGH | CRITICAL"
        varchar sla_status "ON_TRACK | AT_RISK | BREACHED | MET"
        timestamp sla_deadline
        text resolution_notes
        timestamp created_at
        timestamp updated_at
        timestamp resolved_at
        timestamp closed_at
        bigint requester_id FK
        bigint assigned_technician_id FK "nullable"
    }

    AUDIT_LOGS {
        bigint id PK
        varchar action "REQUEST_CREATED | STATUS_CHANGED | ..."
        varchar entity_type
        bigint entity_id
        varchar old_value
        varchar new_value
        text details
        timestamp performed_at
        bigint performed_by_id FK
    }

    NOTIFICATIONS {
        bigint id PK
        varchar type "STATUS_CHANGED | TECHNICIAN_ASSIGNED | ..."
        varchar title
        text message
        boolean read "default false"
        timestamp created_at
        timestamp read_at "nullable"
        bigint recipient_id FK
        bigint related_request_id FK "nullable"
    }

    COMMENTS {
        bigint id PK
        text content
        boolean internal "default false — dahili not"
        timestamp created_at
        timestamp updated_at
        bigint author_id FK
        bigint service_request_id FK
    }

    USERS ||--o{ SERVICE_REQUESTS : "oluşturur (requester)"
    USERS ||--o{ SERVICE_REQUESTS : "atanır (technician)"
    USERS ||--o{ AUDIT_LOGS : "gerçekleştirir"
    USERS ||--o{ NOTIFICATIONS : "alır (recipient)"
    USERS ||--o{ COMMENTS : "yazar (author)"
    SERVICE_REQUESTS ||--o{ NOTIFICATIONS : "ilişkili talep"
    SERVICE_REQUESTS ||--o{ COMMENTS : "yorumlar"
    SERVICE_REQUESTS ||--o{ AUDIT_LOGS : "denetim kaydı"
```
