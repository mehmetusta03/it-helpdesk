# Use Case Diagram

Same diagram and numbers as SRS section 3.

```mermaid
graph LR
    E(["👤 Employee"])
    T(["👤 Technician"])
    M(["👤 Manager"])
    Z(["⏱ Scheduler"])
    V(["👤 Visitor"])

    subgraph SYS["IT Help Desk System"]
        subgraph COMMON["All roles"]
            UC1["UC1 Log in / log out"]
            UC3["UC3 Create request"]
            UC4["UC4 List requests"]
            UC5["UC5 View request details"]
            UC6["UC6 Add / delete comment"]
            UC7["UC7 Manage notifications"]
            UC8["UC8 Manage profile"]
            UC9["UC9 View Kanban board"]
            UC10["UC10 Close / reopen request"]
        end
        subgraph SUPPORT["Technician and Manager"]
            UC11["UC11 Start work / resolve"]
            UC12["UC12 Add resolution note"]
            UC13["UC13 Add internal note"]
        end
        subgraph MGMT["Manager only"]
            UC14["UC14 Assign technician"]
            UC15["UC15 View reports"]
            UC16["UC16 View audit log"]
            UC17["UC17 Run escalation"]
            UC19["UC19 Manage roles"]
            UC20["UC20 Change priority"]
        end
        UC2["UC2 Register"]
        UC18["UC18 Refresh SLA statuses"]
    end

    E --- COMMON
    T --- COMMON
    T --- SUPPORT
    M --- COMMON
    M --- SUPPORT
    M --- MGMT
    Z --- UC18
    V --- UC2
```

An actor connected to a group can use all use cases in that group. Rules for a single request (for example "only the assigned technician") are in the table.

## Use Cases

| Use Case | Actor | Description | Requirement |
|---|---|---|---|
| UC1 Log in / log out | All | Log in and out with username and password | FR-01, FR-06, FR-07 |
| UC2 Register | Visitor | Create a new account | FR-03 |
| UC3 Create request | All | Open a request with description, category, and priority | FR-10, FR-11 |
| UC4 List requests | All | List by role: own, assigned, or all requests | FR-13, FR-15 |
| UC5 View request details | All | Request info, SLA, comments, activity history | FR-12 |
| UC6 Add / delete comment | All | Write a comment; the author or a manager can delete | FR-100, FR-104 |
| UC7 Manage notifications | All | Listing, marking as read, deleting, email address | FR-94, FR-115 |
| UC8 Manage profile | All | Full name, email preference, and password | FR-120 – FR-124 |
| UC9 View Kanban board | All | Track requests in status columns | FR-60 |
| UC10 Close / reopen request | Requester, Manager | Move a RESOLVED request to CLOSED or REOPENED | FR-21 |
| UC11 Start work / resolve | Assigned technician, Manager | IN_PROGRESS and RESOLVED transitions | FR-21, FR-23 |
| UC12 Add resolution note | Assigned technician, Manager | Document the resolution performed | FR-14 |
| UC13 Add internal note | Technician, Manager | Note not visible to employees | FR-101, FR-102 |
| UC14 Assign technician | Manager | Assign and reassign | FR-30, FR-31 |
| UC15 View reports | Manager | KPIs, flow metrics, SLA compliance | FR-70 – FR-75 |
| UC16 View audit log | Manager | All operation records | FR-82 |
| UC17 Run escalation | Manager | Elevate priority of at-risk requests | FR-50 – FR-55 |
| UC19 Manage roles | Manager | Change the role of another account | FR-08 |
| UC20 Change priority | Manager | Raise or lower the priority, keep or restart the deadline | FR-57 |
| UC18 Refresh SLA statuses | Scheduler | Periodic SLA evaluation and warning notifications | FR-43, FR-97 |
