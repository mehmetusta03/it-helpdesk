# Use Case Diagram

## IT Help Desk — Use Cases

```mermaid
graph LR
    subgraph Actors
        E((Employee))
        T((Technician))
        M((Manager))
    end

    subgraph "IT Help Desk System"
        UC1[Log In]
        UC2[Register]
        UC3[Create Request]
        UC4[View My Requests]
        UC5[View Request Details]
        UC6[Add Comment]
        UC7[View Notifications]
        UC8[Mark Notification as Read]
        UC9[Change Status]
        UC10[Add Resolution Notes]
        UC11[Add Internal Note]
        UC12[Assign Technician]
        UC13[View Kanban Board]
        UC14[View Reports]
        UC15[View Audit Log]
        UC16[Run Escalation]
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

## Use Case Descriptions

| Use Case | Actors | Description |
|----------|--------|-------------|
| UC1 — Log In | All | Form-based login with username and password |
| UC2 — Register | Employee | Create a new user account |
| UC3 — Create Request | Employee | Open an IT support request with category, priority and description |
| UC4 — View My Requests | Employee, Technician | List own requests / assigned requests |
| UC5 — View Request Details | All | View request information, status, SLA, comments and audit log |
| UC6 — Add Comment | All | Add a public comment to the request details |
| UC7 — View Notifications | All | List in-app notifications |
| UC8 — Mark Notification as Read | All | Mark single or bulk notifications as read |
| UC9 — Change Status | Technician, Manager | Change request status according to state machine rules |
| UC10 — Add Resolution Notes | Technician | Add resolution description when transitioning to RESOLVED status |
| UC11 — Add Internal Note | Technician, Manager | Add an internal note visible only to authorized roles |
| UC12 — Assign Technician | Manager | Assign or reassign a technician to a request |
| UC13 — Kanban Board | All | Monitor requests in a board view by status columns |
| UC14 — View Reports | Manager | KPI cards, cycle time, SLA compliance rate, workload |
| UC15 — View Audit Log | Manager | View the record of all status changes and significant actions |
| UC16 — Run Escalation | Manager | Trigger automatic priority escalation based on SLA status |
