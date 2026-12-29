# State Machine Diagram

## Service Request State Transitions

```mermaid
stateDiagram-v2
    [*] --> OPEN : Request created

    OPEN --> IN_PROGRESS : Technician assigned
    OPEN --> CLOSED : Cancelled (Manager)

    IN_PROGRESS --> RESOLVED : Technician reported resolution
    IN_PROGRESS --> OPEN : Technician assignment removed

    RESOLVED --> CLOSED : Employee approved / auto-closed
    RESOLVED --> REOPENED : Employee reopened

    REOPENED --> IN_PROGRESS : Technician reassigned

    CLOSED --> [*]

    state OPEN {
        direction LR
        [*] --> SLA_Calculated
        SLA_Calculated --> Notification_Sent
    }

    state IN_PROGRESS {
        direction LR
        [*] --> Being_Worked_On
        Being_Worked_On --> SLA_Check
    }

    note right of OPEN
        SLA timer starts
        Deadline by priority:
        CRITICAL: 4 hours
        HIGH: 8 hours
        MEDIUM: 24 hours
        LOW: 72 hours
    end note

    note right of RESOLVED
        SLA status determined:
        MET or BREACHED
    end note
```

## SLA State Transitions

```mermaid
stateDiagram-v2
    [*] --> ON_TRACK : Request created

    ON_TRACK --> AT_RISK : Approaching deadline (75%)
    ON_TRACK --> MET : Resolved on time

    AT_RISK --> BREACHED : Deadline exceeded
    AT_RISK --> MET : Resolved at the last moment

    BREACHED --> BREACHED : Awaiting resolution
    
    MET --> [*]
    BREACHED --> [*] : Resolved (delayed)

    note right of ON_TRACK
        Initial state when
        request is created
    end note

    note right of BREACHED
        Urgent notification
        sent to Manager
    end note
```

## Valid State Transitions Table

| Current State | Target State | Trigger | Authorization |
|---|---|---|---|
| OPEN | IN_PROGRESS | Technician assignment | MANAGER |
| OPEN | CLOSED | Request cancellation | MANAGER |
| IN_PROGRESS | RESOLVED | Resolution report | TECHNICIAN |
| IN_PROGRESS | OPEN | Assignment removal | MANAGER |
| RESOLVED | CLOSED | Resolution approval | EMPLOYEE, MANAGER |
| RESOLVED | REOPENED | Reopen request | EMPLOYEE |
| REOPENED | IN_PROGRESS | Technician reassignment | MANAGER |
