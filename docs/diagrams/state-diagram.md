# State Machine Diagram

The transitions are those of FR-21, and the conditions those of FR-25 – FR-28 in the [SRS](../SRS.md).

## Service Request Status

```mermaid
stateDiagram-v2
    [*] --> OPEN : request created

    OPEN --> IN_PROGRESS : assigned technician or manager starts work
    IN_PROGRESS --> RESOLVED : assigned technician or manager [resolution note exists]
    RESOLVED --> CLOSED : requester or manager confirms
    RESOLVED --> REOPENED : requester or manager [reopened fewer than 2 times]
    REOPENED --> IN_PROGRESS : assigned technician or manager resumes work

    CLOSED --> [*]

    note right of OPEN
        SLA and first response deadlines start.
        Assigning a technician does not change the status.
    end note

    note right of RESOLVED
        SLA result is set: MET or BREACHED
    end note

    note right of REOPENED
        Resolution time and note are cleared
    end note
```

## Valid Status Transitions

| Current status | Target status | Who | Condition |
|---|---|---|---|
| OPEN | IN_PROGRESS | Assigned technician, MANAGER | – |
| IN_PROGRESS | RESOLVED | Assigned technician, MANAGER | A resolution note exists |
| RESOLVED | CLOSED | Requester, MANAGER | – |
| RESOLVED | REOPENED | Requester, MANAGER | Reopened fewer than 2 times |
| REOPENED | IN_PROGRESS | Assigned technician, MANAGER | – |

Every other transition is rejected. In particular, an OPEN request cannot be closed directly, and an IN_PROGRESS request
cannot return to OPEN. CLOSED is final.

| Priority | SLA (resolution) | First response |
|---|---|---|
| CRITICAL | 4 hours | 30 minutes |
| HIGH | 8 hours | 1 hour |
| MEDIUM | 24 hours | 4 hours |
| LOW | 72 hours | 8 hours |

## SLA Status

```mermaid
stateDiagram-v2
    [*] --> ON_TRACK : request created

    ON_TRACK --> AT_RISK : 75% of the SLA time used
    AT_RISK --> BREACHED : 100% of the SLA time used

    ON_TRACK --> MET : resolved by the deadline
    AT_RISK --> MET : resolved by the deadline
    BREACHED --> [*] : resolved late, stays BREACHED
    MET --> [*]

    MET --> ON_TRACK : request reopened
    BREACHED --> ON_TRACK : request reopened

    note right of AT_RISK
        The assigned technician gets a warning
    end note

    note right of BREACHED
        The assigned technician is notified.
        CRITICAL requests appear as a manager alert.
    end note
```

A scheduled task evaluates unresolved requests every 60 seconds by default. After a reopening, it evaluates the request again
from the original creation time.
