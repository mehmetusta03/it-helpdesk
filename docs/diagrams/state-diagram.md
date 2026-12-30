# State Machine Diagram

## Service Request State Transitions

```mermaid
stateDiagram-v2
    [*] --> OPEN : Request created

    OPEN --> IN_PROGRESS : Assigned technician starts work

    IN_PROGRESS --> RESOLVED : Resolution note written, work finished

    RESOLVED --> CLOSED : Requester accepts
    RESOLVED --> REOPENED : Requester rejects (3 times), then only a manager

    REOPENED --> IN_PROGRESS : Assigned technician resumes work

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

| Current State | Target State | Who | Condition |
|---|---|---|---|
| OPEN | IN_PROGRESS | Assigned technician, manager | none |
| IN_PROGRESS | RESOLVED | Assigned technician, manager | Resolution note is not blank |
| RESOLVED | CLOSED | Requester, manager | none |
| RESOLVED | REOPENED | Requester, manager | Requester: reopened fewer than 3 times. Manager: none |
| REOPENED | IN_PROGRESS | Assigned technician, manager | none |

Every other transition is rejected. Assigning a technician does not change the status.
