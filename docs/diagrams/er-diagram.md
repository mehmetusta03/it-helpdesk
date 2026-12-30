# ER Diagram (Entity-Relationship Diagram)

## Database Entity-Relationship Model

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK "Unique username"
        varchar password "BCrypt hash"
        varchar full_name
        varchar role "EMPLOYEE | TECHNICIAN | MANAGER"
        varchar notification_email "nullable"
        boolean email_notifications_enabled "nullable"
    }

    SERVICE_REQUESTS {
        bigint id PK
        varchar category "HARDWARE | SOFTWARE | ACCESS | NETWORK"
        text description
        varchar status "OPEN | IN_PROGRESS | RESOLVED | CLOSED | REOPENED"
        varchar priority "LOW | MEDIUM | HIGH | CRITICAL"
        varchar sla_status "ON_TRACK | AT_RISK | BREACHED | MET"
        timestamp sla_deadline
        timestamp sla_started_at "nullable, set when the SLA restarts"
        text resolution_notes
        bigint version "optimistic locking"
        timestamp created_at
        timestamp updated_at
        timestamp resolved_at
        timestamp closed_at
        integer reopen_count "default 0"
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
        boolean internal "default false — internal note"
        timestamp created_at
        timestamp updated_at
        bigint author_id FK
        bigint service_request_id FK
    }

    USERS ||--o{ SERVICE_REQUESTS : "creates (requester)"
    USERS ||--o{ SERVICE_REQUESTS : "assigned to (technician)"
    USERS ||--o{ AUDIT_LOGS : "performs"
    USERS ||--o{ NOTIFICATIONS : "receives (recipient)"
    USERS ||--o{ COMMENTS : "writes (author)"
    SERVICE_REQUESTS ||--o{ NOTIFICATIONS : "related request"
    SERVICE_REQUESTS ||--o{ COMMENTS : "comments"
    SERVICE_REQUESTS ||--o{ AUDIT_LOGS : "audit log"
```
