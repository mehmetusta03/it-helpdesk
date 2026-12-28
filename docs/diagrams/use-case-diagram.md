# Use Case Diagram

The use case numbers are the same as in section 3 of the [SRS](../SRS.md), which also contains the detailed scenarios.

```mermaid
graph LR
    E(["👤 Employee"])
    T(["👤 Technician"])
    M(["👤 Manager"])
    Z(["⏱ Scheduler"])
    V(["👤 Visitor"])

    subgraph SYS["IT Help Desk System"]
        subgraph ALL["All roles"]
            UC1["UC1 Sign in / sign out"]
            UC3["UC3 Create request"]
            UC4["UC4 List requests"]
            UC5["UC5 View request detail"]
            UC6["UC6 Add / delete comment"]
            UC7["UC7 Manage notifications"]
            UC8["UC8 Manage profile"]
            UC9["UC9 View Kanban board"]
            UC10["UC10 Close / reopen request"]
        end
        subgraph SUPPORT["Technician and manager"]
            UC11["UC11 Start work / resolve"]
            UC12["UC12 Add resolution note"]
            UC13["UC13 Add internal note"]
        end
        subgraph MGMT["Manager only"]
            UC14["UC14 Assign technician"]
            UC15["UC15 View reports"]
            UC16["UC16 View audit log"]
            UC17["UC17 Run escalation"]
            UC19["UC19 Manage user roles"]
        end
        UC2["UC2 Register"]
        UC18["UC18 Refresh SLA statuses"]
    end

    E --- ALL
    T --- ALL
    T --- SUPPORT
    M --- ALL
    M --- SUPPORT
    M --- MGMT
    Z --- UC18
    V --- UC2
```

An actor connected to a group can use every use case in that group. The diagram shows roles only. Rules that also depend
on who opened the request or who is assigned to it are in the SRS (section 4.3 and the decision tables in section 4.17).

## Use Case Descriptions

| Use case | Actors | Description |
|----------|----------|----------|
| UC1 — Sign in / sign out | All | Form-based sign-in with user name and password; sign-out ends the session |
| UC2 — Register | Visitor | Creating a new account with the EMPLOYEE role |
| UC3 — Create request | All | Opening an IT support request with a category, priority and description |
| UC4 — List requests | All | Own requests (employee), assigned requests (technician) or all requests (manager) |
| UC5 — View request detail | All | Request information, status, SLA, comments and operation history; an employee only for own requests |
| UC6 — Add / delete comment | All | Adding a comment; the author or a manager can delete it |
| UC7 — Manage notifications | All | Listing, marking as read (one or all) and deleting own notifications; notification email address |
| UC8 — Manage profile | All | Full name, email preference and password |
| UC9 — View Kanban board | All | Requests in columns by status |
| UC10 — Close / reopen request | Requester, Manager | Moving a RESOLVED request to CLOSED or REOPENED |
| UC11 — Start work / resolve | Assigned technician, Manager | Moving a request to IN_PROGRESS and RESOLVED according to the state machine |
| UC12 — Add resolution note | Assigned technician, Manager | Describing the solution |
| UC13 — Add internal note | Technician, Manager | A note that employees cannot see |
| UC14 — Assign technician | Manager | Assigning or reassigning a technician |
| UC15 — View reports | Manager | KPI cards, flow metrics, SLA compliance and workload |
| UC16 — View audit log | Manager | Records of status changes and other important operations |
| UC17 — Run escalation | Manager | Raising the priority of requests at SLA risk or in breach |
| UC18 — Refresh SLA statuses | Scheduler | Periodic SLA evaluation and warning notifications |
| UC19 — Manage user roles | Manager | Giving other users the TECHNICIAN or MANAGER role |
