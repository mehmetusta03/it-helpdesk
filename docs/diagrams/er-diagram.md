# Entity-Relationship Diagram

The columns below follow the Flyway migrations `V1` to `V3`.

```mermaid
erDiagram
    USERS {
        bigint id PK
        varchar username UK "unique user name"
        varchar password "BCrypt hash"
        varchar full_name
        varchar role "EMPLOYEE | TECHNICIAN | MANAGER"
        varchar notification_email "nullable"
        boolean email_notifications_enabled "null counts as enabled"
    }

    SERVICE_REQUESTS {
        bigint id PK
        varchar category "HARDWARE | SOFTWARE | ACCESS | NETWORK"
        varchar description "max 255 characters"
        varchar status "OPEN | IN_PROGRESS | RESOLVED | CLOSED | REOPENED"
        varchar priority "LOW | MEDIUM | HIGH | CRITICAL"
        varchar sla_status "ON_TRACK | AT_RISK | BREACHED | MET"
        timestamp sla_deadline
        text resolution_notes
        timestamp created_at
        timestamp updated_at
        timestamp resolved_at "nullable"
        timestamp closed_at "nullable"
        integer reopen_count "limit 2, see FR-28"
        timestamp response_deadline "nullable"
        timestamp first_responded_at "nullable"
        bigint requester_id FK
        bigint assigned_technician_id FK "nullable"
    }

    AUDIT_LOGS {
        bigint id PK
        varchar action "REQUEST_CREATED | STATUS_CHANGED | ..."
        varchar entity_type
        bigint entity_id "no foreign key"
        varchar old_value
        varchar new_value
        text details
        timestamp performed_at
        bigint performed_by_id FK "nullable"
    }

    NOTIFICATIONS {
        bigint id PK
        varchar type "STATUS_CHANGED | TECHNICIAN_ASSIGNED | ..."
        varchar title
        text message
        boolean read
        timestamp created_at
        timestamp read_at "nullable"
        bigint recipient_id FK
        bigint related_request_id FK "nullable"
    }

    COMMENTS {
        bigint id PK
        text content
        boolean internal "true for an internal note"
        timestamp created_at
        timestamp updated_at
        bigint author_id FK
        bigint service_request_id FK
    }

    USERS ||--o{ SERVICE_REQUESTS : "opens (requester)"
    USERS |o--o{ SERVICE_REQUESTS : "is assigned (technician)"
    USERS |o--o{ AUDIT_LOGS : "performs"
    USERS ||--o{ NOTIFICATIONS : "receives (recipient)"
    USERS ||--o{ COMMENTS : "writes (author)"
    SERVICE_REQUESTS |o--o{ NOTIFICATIONS : "related request"
    SERVICE_REQUESTS ||--o{ COMMENTS : "has"
```

An audit record refers to a request through `entity_type` and `entity_id`. There is no foreign key between the two
tables, so the diagram shows no relationship line.
