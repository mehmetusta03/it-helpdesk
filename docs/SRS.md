# Software Requirements Specification (SRS)

**Project:** IT Help Desk & Service Request Workflow
**Version:** 1.13
**Date:** 30 December 2026
**Course:** Software Engineering — Fall 2026, Manisa Celal Bayar University, Computer Engineering
**Team:** Group 4 / Team 37
**Prepared by:** Ruhi Ensar Baştopçu (Documentation Engineer)
**Jira:** KAN-32, KAN-40

> This version describes the code of version 1.13 (30 December 2026).
> Requirements describe the intended behavior of the system. Where the code does not fully meet a requirement,
> a **Partial** note and a link to the relevant item in Section 9 are provided.

## Table of Contents

1. [Introduction](#1-introduction)
   - 1.1–1.5 Purpose, Scope, Definitions, Technology, Related Documents
   - 1.6 [Stakeholders](#16-stakeholders)
   - 1.7 [Elicitation and Analysis](#17-elicitation-and-analysis)
2. [Overall Description](#2-overall-description)
3. [Use Case Model](#3-use-case-model)
   - 3.1–3.3 Use Case Diagram, Use Case List, Detailed Scenarios
   - 3.4 [Acceptance Criteria](#34-acceptance-criteria)
   - 3.5 [User Requirements](#35-user-requirements)
4. [Functional Requirements](#4-functional-requirements)
   - 4.1–4.15 Functional requirement groups
   - 4.16 [Requirement Details](#416-requirement-details)
   - 4.17 [Decision Table](#417-decision-table)
   - 4.18 [Form-Based Specifications](#418-form-based-specifications)
5. [Data Model](#5-data-model)
6. [Non-Functional Requirements](#6-non-functional-requirements)
7. [System Architecture](#7-system-architecture)
8. [Test Report](#8-test-report)
9. [Known Limitations and Open Issues](#9-known-limitations-and-open-issues)
10. [Revision History](#10-revision-history)

---

## 1. Introduction

### 1.1 Purpose
This document defines the functional and non-functional requirements, architecture, and test results of the IT Help Desk system.
Target audience: the development team, course evaluators, and anyone who will take over the system.

### 1.2 Scope
The system is a web-based application built with **Kanban** methodology that enables employees in an organization to create IT support requests (hardware, software, access, network), technicians to process those requests, and managers to monitor workflow through SLA tracking and reports.

### 1.3 Definitions
| Term | Description |
|---|---|
| Request (Service Request) | An IT support ticket created by an employee |
| SLA | A commitment for the time within which a request must be resolved based on its priority |
| WIP | The number of concurrently active work items (Work In Progress) |
| Cycle time | In this system: the time from request creation to resolution (`resolvedAt`) (see Section 9, item 14) |
| Lead time | In this system: the time from request creation to closure (`closedAt`) |
| Escalation | Automatic increase of a request's priority |
| Audit log | Record of significant operations; the application has no edit or delete functionality for these |
| Internal note | A comment visible only to TECHNICIAN and MANAGER roles |

### 1.4 Technology
| Area | Technology |
|---|---|
| Application | Java 17, Spring Boot 3.5.16, Spring Security, Spring Data JPA, Spring Mail, Thymeleaf |
| Database | PostgreSQL 16 (development and production), H2 (test), Flyway |
| Documentation | springdoc-openapi 2.10.0 (Swagger UI) |
| Monitoring | Spring Boot Actuator, Micrometer, Prometheus, Grafana |
| Testing | JUnit 5, Mockito, MockMvc, JaCoCo, Playwright, axe-core |
| CI/CD | Maven, GitHub Actions, Docker / Docker Compose, Gitleaks, CodeQL, Trivy |

### 1.5 Related Documents
| Document | Content |
|---|---|
| [deployment.md](deployment.md) | Installation, production settings, monitoring |
| [api.md](api.md) | Swagger / OpenAPI usage |
| [diagrams/](diagrams/) | Detailed UML diagrams (Week 4). Where they conflict with this document, this document takes precedence. |
| [week5-ui-accessibility-report.md](week5-ui-accessibility-report.md) | Accessibility and browser tests |

### 1.6 Stakeholders

| Stakeholder | Goals | Decision Authority |
|---|---|---|
| **IT Department Manager** (client) | Reduce resolution time, meet SLA deadlines, see workload and bottlenecks | Requirements, priorities and escalation rules |
| **Employees** | Submit requests quickly, get updates, follow the status without calling the IT office | Close or reopen their own resolved requests |
| **IT Technicians** | Clear descriptions, a manageable number of requests, documented solutions | Work on requests assigned to them |

These are the roles in the project topic. No real organization is involved. A school friend of Mehmet played the client on 30 December 2026 ([customer-feedback.md](customer-feedback.md)).

### 1.7 Elicitation and Analysis

**How the requirements were found**

1. **Document analysis:** the project topic of the course names the workflow, the roles, the SLA deadlines and the change challenge (escalation).
2. **Team analysis:** the team put itself in the place of the three roles and wrote down how each one would use the system.
3. **Gap audit (28 December 2026):** the running application was compared with the topic and the SRS. The findings became the cards KAN-33 to KAN-52.
4. **Use of the product:** team members tried changes in the browser. This led, for example, to the rule that a manager decides about the deadline (FR-57).

**Limit:** version 1.2 of this document described interviews and an observation of a manual process. There is no record of them, so the text was removed on 30 December 2026. A review with a client role-player took place on 30 December 2026, after the product was built. It is recorded in [customer-feedback.md](customer-feedback.md).

**Assumptions**
- One organization uses the system.
- Email is optional; notifications in the application are enough for daily work.
- Four categories (HARDWARE, SOFTWARE, ACCESS, NETWORK) and four priorities are enough.
- Only a manager assigns technicians, so that the workload stays balanced (FR-30).

---

## 2. Overall Description

### 2.1 User Roles
| Role | Authorization Summary |
|---|---|
| **EMPLOYEE** | Creates requests, lists own requests, writes comments, closes or reopens resolved requests. Cannot move a request to IN_PROGRESS or RESOLVED status. |
| **TECHNICIAN** | Processes assigned requests, moves status to IN_PROGRESS and RESOLVED, adds resolution notes and internal notes. |
| **MANAGER** | Lists all requests. Assigns or reassigns technicians, accesses reports under `/manager/**`, audit log, and escalation execution. |

### 2.2 Assumptions
- Users authenticate with form-based login.
- All three roles can create requests.
- The system serves a single organization; multi-tenant architecture is out of scope.
- The application renders HTML on the server side; it does not provide a JSON REST API.
- The interface is in Turkish. The text in the "Detay" column of the audit log is still in English.
- The application serves HTTP; if HTTPS is required, a reverse proxy should be placed in front of it.

---

## 3. Use Case Model

### 3.1 Use Case Diagram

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

An actor being connected to a group means they can use all use cases in that group.

### 3.2 Use Case List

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

### 3.3 Detailed Scenarios

**UC3: Create Request**

| | |
|---|---|
| Precondition | The user is logged in. |
| Main Flow | 1. User opens the `/requests/new` form. 2. Enters description, category, and priority. 3. System saves the request in OPEN status and calculates the SLA deadline. 4. System writes REQUEST_CREATED to the audit log. 5. User returns to the `/dashboard` page. |
| Alternative | The form requires a description and limits it to 255 characters. |
| Postcondition | The request appears in the owner's list and in the "Open" column of the Kanban board. |

**UC14 + UC11: Assign Technician and Resolve Request**

| | |
|---|---|
| Precondition | The request is in OPEN status. |
| Main Flow | 1. Manager selects a technician; status does not change. 2. Both the technician and the request owner receive a notification. 3. Technician moves the request to IN_PROGRESS. 4. Technician writes a resolution note and moves the request to RESOLVED. 5. System determines SLA result as MET or BREACHED and notifies the relevant parties. |
| Alternative | 1a. If the assignor is not a manager or the selected person is not a technician, the operation is rejected. 3a. If the transition is invalid or the user is an EMPLOYEE, an error message is shown and the status remains unchanged. |
| Postcondition | The request is in RESOLVED status; assignment and status changes are in the audit log. |

**UC10: Close or Reopen Request**

| | |
|---|---|
| Precondition | The request is in RESOLVED status. |
| Main Flow | 1. User reviews the resolution. 2. Moves the request to CLOSED. 3. System records the closure time. |
| Alternative | 2a. If the issue persists, the request is moved to REOPENED; resolution time is cleared and the request can be moved back to IN_PROGRESS. After 3 reopenings only a manager can reopen the request; the requester can still close it. |
| Postcondition | CLOSED is a terminal state and cannot be reversed. |

**UC17: Run Escalation**

| | |
|---|---|
| Precondition | The user has the MANAGER role. |
| Main Flow | 1. Manager initiates escalation from the report page. 2. System scans unresolved requests. 3. Requests matching the rule have their priority elevated by one level, an audit log entry is written, and notifications are sent to the relevant parties. 4. The number of escalated requests is displayed. |
| Alternative | 3a. If the request is already CRITICAL, the priority does not change; if its SLA has been breached, it is listed as a manager alert on the report page. |

### 3.4 Acceptance Criteria

The following acceptance criteria use Given–When–Then format for key implemented work items.

**AC-01: Request creation (FR-10, FR-11)**

> **Given** an authenticated user on the `/requests/new` page,
> **When** the user submits a valid description, selects category HARDWARE and priority HIGH,
> **Then** the system creates a request in OPEN status, sets the SLA deadline to creation time + 8 hours, writes a REQUEST_CREATED audit log entry, and redirects the user to `/dashboard` where the new request appears.

**AC-02: Valid status transition (FR-21, FR-23)**

> **Given** a request in OPEN status assigned to a technician,
> **When** the technician changes the status to IN_PROGRESS,
> **Then** the system accepts the transition, writes a STATUS_CHANGED audit log entry, and sends a notification to the request owner.

**AC-03: Invalid status transition — employee restriction (FR-22, FR-23)**

> **Given** a request in OPEN status and a user with the EMPLOYEE role,
> **When** the employee attempts to change the status to IN_PROGRESS,
> **Then** the system rejects the transition with an error message and the status remains OPEN.

**AC-04: Resolution notes required before resolving (FR-14)**

> **Given** a request in IN_PROGRESS status,
> **When** a technician attempts to move the request to RESOLVED without providing a resolution note (null or blank),
> **Then** the system rejects the transition and the request remains IN_PROGRESS.
>
> **When** the technician provides a non-blank resolution note and moves the request to RESOLVED,
> **Then** the system accepts the transition and records the resolution note.

**AC-05: Reopening after the limit (FR-21)**

> **Given** a request in RESOLVED status that has already been reopened 3 times,
> **When** the request owner attempts to reopen it again,
> **Then** the system rejects the transition and says that only a manager can reopen the request,
> **And** a manager can reopen it.

**AC-06: SLA status calculation (FR-42)**

> **Given** a request with priority HIGH (8-hour SLA) created at 09:00,
> **When** the current time is 14:00 (62.5% elapsed) and the request is not yet resolved,
> **Then** the SLA status is ON_TRACK.
>
> **When** the current time is 15:00 (75% elapsed),
> **Then** the SLA status changes to AT_RISK.
>
> **When** the current time is 17:00 (100% elapsed),
> **Then** the SLA status changes to BREACHED.

**AC-07: Automatic escalation (FR-50, FR-51)**

> **Given** an unresolved request in AT_RISK SLA status with priority LOW and no assigned technician,
> **When** the manager triggers escalation,
> **Then** the system elevates the priority from LOW to MEDIUM, writes a PRIORITY_ESCALATED audit log entry, and sends notifications to relevant users.

**AC-08: No staff role at registration (FR-03)**

> **Given** a visitor on the `/register` page,
> **When** the visitor sends the MANAGER role with a direct POST,
> **Then** the account is created with the EMPLOYEE role and cannot open the manager pages.

### 3.5 User Requirements

User requirements describe high-level needs from the stakeholder perspective. Each user requirement expands into one or more system-level functional requirements.

| Field | UR-01 |
|---|---|
| **ID** | UR-01 |
| **Statement** | Employees shall be able to submit IT support requests and track their status through resolution. |
| **Classification** | User-level, Functional |
| **Source** | Course topic; team analysis |
| **Rationale** | A request by email or phone has no visible status. |
| **Priority** | High |
| **Dependencies** | None |
| **Status** | Implemented |
| **Version** | 1.0 |
| **Verification** | Demonstrate request creation, listing, and status tracking through the UI; acceptance tests AC-01, AC-02. |
| **Traces to** | FR-10, FR-11, FR-12, FR-13, FR-20 |

| Field | UR-02 |
|---|---|
| **ID** | UR-02 |
| **Statement** | Technicians shall receive assigned requests with clear descriptions and be able to document the resolution performed. |
| **Classification** | User-level, Functional |
| **Source** | Course topic (resolution criteria); team analysis |
| **Rationale** | Structured information and a written solution help the requester and later work. |
| **Priority** | High |
| **Dependencies** | UR-01 |
| **Status** | Implemented |
| **Version** | 1.1 (resolution notes made mandatory in v1.1) |
| **Verification** | Demonstrate assignment notification, resolution note entry, and transition to RESOLVED; acceptance test AC-04. |
| **Traces to** | FR-14, FR-21, FR-30, FR-31, FR-90, FR-91 |

| Field | UR-03 |
|---|---|
| **ID** | UR-03 |
| **Statement** | The IT Manager shall be able to monitor service performance through SLA compliance rates, cycle times, and workload distribution. |
| **Classification** | User-level, Functional |
| **Source** | Course topic; team analysis |
| **Rationale** | A manager needs figures to see delays and workload. |
| **Priority** | High |
| **Dependencies** | UR-01, UR-02 |
| **Status** | Implemented |
| **Version** | 1.0 |
| **Verification** | Demonstrate report page with KPI cards, SLA compliance rate, and cycle time statistics; FR coverage check. |
| **Traces to** | FR-40–43, FR-70–75 |

| Field | UR-04 |
|---|---|
| **ID** | UR-04 |
| **Statement** | The system shall automatically track SLA deadlines and escalate at-risk requests so that critical issues are not overlooked. |
| **Classification** | User-level, Functional |
| **Source** | Course topic (SLA and change challenge) |
| **Rationale** | Manual priority tracking fails when workload is high; automated escalation ensures timely attention. |
| **Priority** | Medium |
| **Dependencies** | UR-01, UR-03 |
| **Status** | Implemented |
| **Version** | 1.0 |
| **Verification** | Demonstrate SLA status refresh, AT_RISK/BREACHED detection, and escalation execution; acceptance tests AC-06, AC-07. |
| **Traces to** | FR-40–43, FR-50–56, FR-97 |

| Field | UR-05 |
|---|---|
| **ID** | UR-05 |
| **Statement** | All significant operations shall be recorded in an audit trail so that the IT Manager can review actions and resolve disputes. |
| **Classification** | User-level, Functional |
| **Source** | Team analysis |
| **Rationale** | Accountability requires knowing who changed what and when. |
| **Priority** | Medium |
| **Dependencies** | UR-01 |
| **Status** | Partially implemented (see Section 9, item 12) |
| **Version** | 1.0 |
| **Verification** | Demonstrate audit log entries for status changes, assignments, and escalation; check FR-80–82 coverage. |
| **Traces to** | FR-24, FR-31, FR-54, FR-80–82, FR-105 |

| Field | UR-06 |
|---|---|
| **ID** | UR-06 |
| **Statement** | Users shall be able to reopen a resolved request if the issue persists, with a limit to prevent indefinite cycling. |
| **Classification** | User-level, Functional |
| **Source** | Course topic (reopening limits); client role-player (30 December 2026, CR-12) |
| **Rationale** | Employees need recourse when a fix does not hold, but unlimited reopening blocks throughput and distorts metrics. |
| **Priority** | Medium |
| **Dependencies** | UR-01, UR-02 |
| **Status** | Implemented |
| **Version** | 1.2 (limit added in 1.1; manager may reopen after the limit in 1.2) |
| **Verification** | Demonstrate reopen flow up to limit and a manager reopening after it; acceptance test AC-05. |
| **Traces to** | FR-21 |

---

## 4. Functional Requirements

### 4.1 Authentication and Authorization
| ID | Requirement |
|---|---|
| FR-01 | The system shall provide form-based login with username and password (`/login`). |
| FR-02 | Passwords shall be stored using BCrypt. |
| FR-03 | The system shall provide a registration page (`/register`). Every new account has the EMPLOYEE role; a role sent with the request is ignored. The server shall reject passwords shorter than 8 characters. |
| FR-04 | All pages except `/login`, `/register`, and static resources (`/css`, `/js`, `/images`) shall require authentication. |
| FR-05 | `/manager/**` shall be accessible only to the MANAGER role. |
| FR-06 | After successful login, the user shall be redirected to `/dashboard`; on logout, the user shall return to `/login?logout`. |
| FR-07 | Logout shall be performed via a POST request carrying a CSRF token and shall terminate the session. |
| FR-08 | A MANAGER shall be able to change the role of another account (`/manager/users`). Managers cannot change their own role, so at least one manager always remains. A technician who still has assigned requests that are not CLOSED keeps the role. |
| FR-09 | If no manager exists at startup, the system shall create one from `HELPDESK_ADMIN_USERNAME` and `HELPDESK_ADMIN_PASSWORD`. |

### 4.2 Request Management
| ID | Requirement |
|---|---|
| FR-10 | Users shall be able to create a request with description, category (HARDWARE, SOFTWARE, ACCESS, NETWORK), and priority (`/requests/new`). |
| FR-11 | A new request shall be created in OPEN status; the creating user shall be recorded as the `requester`. |
| FR-12 | Users shall be able to view request details (`/requests/{id}`). An EMPLOYEE may open only their own requests. A TECHNICIAN may open every request, because technicians share one queue. A MANAGER may open every request. |
| FR-13 | The main page shall list by role: EMPLOYEE sees their own requests, TECHNICIAN sees assigned requests, MANAGER sees all requests. Filtering by status, priority, category, and SLA status shall also be available. **Partial:** filtering exists in the service layer but not in the UI (item 13). |
| FR-14 | The assigned TECHNICIAN and a MANAGER shall be able to add resolution notes (`/requests/{id}/resolve`). Resolution notes are required before a request can be marked as RESOLVED; the system rejects the transition if notes are null or blank. |
| FR-15 | Request lists (default 10) and notifications (default 20) shall be paginated, with the newest record first. |

### 4.3 State Machine (Workflow)
| ID | Requirement |
|---|---|
| FR-20 | Request statuses: OPEN, IN_PROGRESS, RESOLVED, CLOSED, REOPENED. |
| FR-21 | Valid transitions: OPEN → IN_PROGRESS; IN_PROGRESS → RESOLVED; RESOLVED → CLOSED or REOPENED; REOPENED → IN_PROGRESS. CLOSED is a terminal state. The requester may reopen a request at most 3 times. After that only a MANAGER may reopen it, and the request page tells the requester so. |
| FR-22 | Invalid transition attempts shall be rejected with an error message. |
| FR-23 | Only the assigned TECHNICIAN or a MANAGER may move a request to IN_PROGRESS or RESOLVED. Only the requester or a MANAGER may move it to CLOSED or REOPENED. |
| FR-24 | Every status change shall be written to the audit log. |
| FR-25 | The status-change form (`POST /requests/{id}/status`) shall submit the request version seen when the page was opened. If the supplied version is outdated, the server shall reject the change with a reload message, preserve the newer request, and write no status-change audit entry. An authorized user may reload and submit a valid transition; concurrent writes shall be protected by optimistic locking. SLA updates may invalidate a version. Requests without a version shall retain existing authorization and transition behaviour; other forms are unchanged. |

```
OPEN ──► IN_PROGRESS ──► RESOLVED ──► CLOSED
              ▲              │
              │              ▼
              └──────── REOPENED
```

### 4.4 Technician Assignment
| ID | Requirement |
|---|---|
| FR-30 | Only the MANAGER role shall be able to assign or reassign a technician (`/requests/{id}/assign`). |
| FR-31 | Assignment operations shall be written to the audit log (TECHNICIAN_ASSIGNED). |

### 4.5 SLA Tracking
| ID | Requirement |
|---|---|
| FR-40 | SLA durations by priority: CRITICAL 4 hours, HIGH 8 hours, MEDIUM 24 hours, LOW 72 hours. |
| FR-41 | SLA deadline = creation time + priority duration. |
| FR-42 | SLA status: ON_TRACK (< 75%), AT_RISK (75% and above), BREACHED (100% and above or resolved after deadline), MET (resolved before deadline). The percentage is measured from the SLA start to the deadline. The SLA starts at creation, or at the time of a restart (FR-57). |
| FR-43 | The system shall periodically refresh the SLA statuses of open requests (OPEN, IN_PROGRESS, REOPENED) via a scheduled task (default 60 seconds, `helpdesk.sla.refresh-ms`). |

### 4.6 Automatic Escalation
| ID | Requirement |
|---|---|
| FR-50 | Requests in AT_RISK status without an assigned technician shall have their priority elevated by one level. |
| FR-51 | Requests in BREACHED status shall have their priority elevated by one level. |
| FR-52 | Priority order: LOW → MEDIUM → HIGH → CRITICAL; CRITICAL remains unchanged. |
| FR-53 | RESOLVED and CLOSED requests shall not be escalated. |
| FR-54 | Each escalation shall be written to the audit log (PRIORITY_ESCALATED). |
| FR-55 | MANAGER shall be able to manually trigger escalation (`POST /manager/reports/escalation/run`). |
| FR-56 | CRITICAL priority requests with breached SLAs shall be shown as manager alerts on the report page. |
| FR-57 | A MANAGER shall be able to raise or lower the priority of a request that is not RESOLVED or CLOSED (`POST /requests/{id}/priority`) and choose whether the deadline is kept or the SLA time restarts with the new priority. The change is written to the audit log (PRIORITY_CHANGED); after a restart the entry contains the previous deadline and status. The automatic escalation (FR-50, FR-51) keeps the deadline. |

### 4.7 Kanban Board
| ID | Requirement |
|---|---|
| FR-60 | The system shall display requests on a Kanban board organized by status columns (`/dashboard`, `/kanban`). All five statuses, including REOPENED, now appear in dedicated columns (issue 9 resolved; Week6RegressionTest). An EMPLOYEE sees only their own requests on both boards. |

### 4.8 Reporting (MANAGER)
| ID | Requirement |
|---|---|
| FR-70 | Cycle time and lead time (per-request and average) shall be calculated. |
| FR-71 | Work item age, throughput (by date range), and current WIP shall be calculated. |
| FR-72 | Requests shall be counted by status, priority, and category and displayed as distributions. |
| FR-73 | SLA compliance rate and SLA breach count shall be displayed. |
| FR-74 | Technician workload shall be displayed. |
| FR-75 | The report page (`/manager/reports`) shall provide a summary with KPI cards. |

### 4.9 Audit Log
| ID | Requirement |
|---|---|
| FR-80 | Record types: REQUEST_CREATED, STATUS_CHANGED, TECHNICIAN_ASSIGNED, PRIORITY_ESCALATED, RESOLUTION_ADDED, SLA_BREACHED, REQUEST_REOPENED, COMMENT_ADDED, ROLE_CHANGED, PRIORITY_CHANGED. ROLE_CHANGED is written when a manager changes a user's role (FR-08): entity type `User`, the user's ID, the old and new role, and the manager; a rejected change and the same role chosen again write no record (KAN-46). SLA_BREACHED is written once when a request misses its deadline: by the SLA refresh, by a late resolution, or before a manager restarts the SLA time. It has no user (shown as "Sistem") and its details show the missed deadline. The same request with the same deadline gets no second record, also after a reopening; a new deadline that is missed gets its own record (KAN-46). **Limit:** no records are added for requests that were already BREACHED before this version was installed. **Partial:** RESOLUTION_ADDED is defined but not generated (item 12). |
| FR-81 | Each record shall include the performing user, timestamp, entity type and ID, old and new values. |
| FR-82 | MANAGER shall be able to view audit records (`/manager/reports/audit`). |

### 4.10 Notification System (KAN-20)
| ID | Requirement |
|---|---|
| FR-90 | On status change, in-app notifications shall be sent to the request owner and assigned technician. |
| FR-91 | On technician assignment, notifications shall be sent to both the technician and the request owner. |
| FR-92 | On SLA warning and breach, notifications shall be sent to the assigned technician. |
| FR-93 | On priority escalation, notifications shall be sent to the relevant users. |
| FR-94 | Users shall be able to view, mark as read, and delete their notifications (`/notifications`). Read/delete operations are restricted to the authenticated recipient (issue 8 resolved; Week6RegressionTest). |
| FR-95 | The menu shall display an unread notification count badge on every page. |
| FR-96 | Notification types: STATUS_CHANGED, TECHNICIAN_ASSIGNED, SLA_WARNING, SLA_BREACHED, COMMENT_ADDED, REQUEST_CREATED, PRIORITY_ESCALATED. **Partial:** REQUEST_CREATED is defined but not generated (item 12). |
| FR-97 | When SLA status changes to AT_RISK or BREACHED, notifications shall be automatically generated during the scheduled SLA refresh. |

### 4.11 Comment and Internal Note System (KAN-22)
| ID | Requirement |
|---|---|
| FR-100 | Users shall be able to add comments to the requests they may view (FR-12). |
| FR-101 | TECHNICIAN and MANAGER shall be able to create internal notes; EMPLOYEE shall not. |
| FR-102 | Internal notes shall be visible only to TECHNICIAN and MANAGER roles; EMPLOYEE shall not see internal notes. |
| FR-103 | When a comment is added, notifications shall be sent to the relevant users (for internal notes, only to the technician). |
| FR-104 | A comment shall only be deletable by the author or a MANAGER. |
| FR-105 | Each comment addition shall be written to the audit log (COMMENT_ADDED). |

### 4.12 Email Notifications (KAN-21)
| ID | Requirement |
|---|---|
| FR-110 | When an in-app notification is generated, if the recipient has a notification email address defined and email notifications are enabled, an email shall also be sent for the same event (Spring Mail). |
| FR-111 | Emails shall be sent after the database transaction has been successfully committed; no emails shall be sent for rolled-back transactions. |
| FR-112 | Emails shall contain only the request number and event type, without sensitive details such as the request description; users shall be directed to the application for details. |
| FR-113 | Email sending failures shall not break the application transaction; they shall only be logged. |
| FR-114 | Email sending shall be disabled by default; it shall be enabled with `HELPDESK_MAIL_ENABLED=true` and a sender address (`HELPDESK_MAIL_FROM`). SMTP settings shall be provided via environment variables. |
| FR-115 | Users shall be able to save a notification email address from the `/notifications` page or remove it by leaving it empty. |

### 4.13 User Profile (KAN-23)
| ID | Requirement |
|---|---|
| FR-120 | Logged-in users shall be able to view their profile page (`/profile`). |
| FR-121 | Users shall be able to update full name, notification email address, and email notification on/off preference (`POST /profile`). Full name must not be empty (max 100 characters); email must be in valid format (max 254 characters). |
| FR-122 | Users shall be able to change their password (`POST /profile/password`). Current password must be verified, new password must be at least 8 characters, must match the confirmation, and must be different from the current password. |
| FR-123 | When email notifications are disabled, in-app notifications shall not be affected. For accounts where the preference field is null (opened before the feature), email notifications shall be considered enabled. |
| FR-124 | Users shall not be able to change their role or username from the profile page. |

### 4.14 API Documentation (KAN-27)
| ID | Requirement |
|---|---|
| FR-130 | All HTTP endpoints shall be documented in OpenAPI format and displayed in the Swagger interface (`/swagger-ui.html`, `/v3/api-docs`). |
| FR-131 | API documentation shall be accessible only to logged-in users and shall be disabled in production (`API_DOCS_ENABLED`). |

### 4.15 Monitoring and Logging
| ID | Requirement |
|---|---|
| FR-140 | The application shall provide a readiness check that includes database connectivity (`/actuator/health/readiness`). |
| FR-141 | HTTP request counts and request counts by status and SLA shall be exposed in Prometheus format (`/actuator/prometheus`). |
| FR-142 | Actuator shall run on a separate port (8081) and this port shall not be exposed externally. |
| FR-143 | Each request shall be assigned an ID; the ID shall be present in the `X-Request-Id` header and in log lines. |
| FR-144 | Each request's method, path, status code, and duration shall be logged; query parameters and form fields shall not be logged. |
| FR-145 | Successful and failed login attempts shall be logged; on failure, the username shall not be written. |
| FR-146 | Optional Prometheus and Grafana services shall provide alerts for unreachable application, high error rate, and SLA breach. |

### 4.16 Requirement Details

The following table provides the extended requirement attributes for six key functional requirements, as required by the SRS template.

| Attribute | FR-01 | FR-10 | FR-14 |
|---|---|---|---|
| **Source** | Team analysis | Course topic | Course topic (resolution criteria) |
| **Rationale** | Secure authentication is a prerequisite for role-based access | Core system capability; replaces email-based requests | Ensures resolutions are documented for future reference and accountability |
| **Priority** | High | High | High |
| **Dependencies** | None | FR-01 (authentication required) | FR-21 (transition to RESOLVED) |
| **Status** | Implemented | Implemented | Implemented (v1.1 — made mandatory) |
| **Version** | 1.0 | 1.0 | 1.1 |
| **Verification** | Integration test: valid login redirects to dashboard; invalid login shows error | Integration test: POST to `/requests/new` creates request in OPEN status with correct SLA | Unit test (TDD Cycle #1): transition to RESOLVED rejected when resolution note is null or blank |

| Attribute | FR-21 | FR-40 | FR-50 |
|---|---|---|---|
| **Source** | Course topic; reopen limit added by CR-03 | Course topic; durations set by the team | Course topic (change challenge) |
| **Rationale** | Controlled lifecycle prevents invalid states; reopen limit prevents infinite cycling | SLA deadlines provide measurable accountability for response times | Automated escalation prevents at-risk requests from being overlooked |
| **Priority** | High | High | Medium |
| **Dependencies** | FR-10 (request must exist) | FR-10 (request with priority) | FR-40–42 (SLA status must be calculated) |
| **Status** | Implemented (v1.1 — reopen limit added) | Implemented | Implemented |
| **Version** | 1.1 | 1.0 | 1.0 |
| **Verification** | Unit tests (TDD Cycles #2, #4): reopen count tracked, 4th reopening rejected for the requester and allowed for a manager; state machine test for all valid/invalid transitions | Unit test: SLA deadline = creation + priority duration; scheduled refresh updates status | Integration test: escalation elevates priority by one level; CRITICAL unchanged; audit entry written |

### 4.17 Decision Table

**SLA Status Determination (FR-42)**

The SLA status of a request depends on the percentage of elapsed time relative to the SLA deadline and whether the request has been resolved.

| Condition | | | | |
|---|---|---|---|---|
| Elapsed time < 75% of SLA duration | Y | N | N | — |
| Elapsed time ≥ 75% and < 100% | N | Y | N | — |
| Elapsed time ≥ 100% | N | N | Y | — |
| Request resolved before deadline | — | — | — | Y |
| Request resolved after deadline | — | — | — | N |
| **Action** | | | | |
| SLA status = ON_TRACK | ✓ | | | |
| SLA status = AT_RISK | | ✓ | | |
| SLA status = BREACHED | | | ✓ | ✓ (resolved late) |
| SLA status = MET | | | | ✓ (resolved on time) |

**Notes:**
- "Resolved" means the request has reached RESOLVED or CLOSED status.
- Once a request is resolved, the final SLA status is MET (resolved before deadline) or BREACHED (resolved after deadline), regardless of the percentage at time of resolution.
- The scheduled SLA refresh task (FR-43) recalculates status for open requests (OPEN, IN_PROGRESS, REOPENED) every 60 seconds.

### 4.18 Form-Based Specifications

**Form 1: Create Request (`/requests/new`)**

| Field | Type | Constraints | Default | Error |
|---|---|---|---|---|
| Description | Text area | Required; max 255 characters | (empty) | "Description is required" / "Description must not exceed 255 characters" |
| Category | Dropdown | Required; values: HARDWARE, SOFTWARE, ACCESS, NETWORK | HARDWARE | — |
| Priority | Dropdown | Required; values: LOW, MEDIUM, HIGH, CRITICAL | MEDIUM | — |

| Precondition | User is authenticated (any role). |
|---|---|
| Submit action | POST `/requests/new` |
| Success | Request created in OPEN status; SLA deadline calculated; audit log entry written; redirect to `/dashboard`. |
| Failure | Validation errors displayed inline; form values preserved. |

**Form 2: User Registration (`/register`)**

| Field | Type | Constraints | Default | Error |
|---|---|---|---|---|
| Username | Text input | Required; unique; 3–50 characters | (empty) | "Username is required" / "Username already exists" |
| Password | Password input | Required; minimum 8 characters (browser and server) | (empty) | "Şifre en az 8 karakter olmalıdır." |
| Confirm Password | Password input | Required; must match Password | (empty) | "Passwords do not match" |
| Full Name | Text input | Required; 2–100 characters | (empty) | "Full name is required" |

| Precondition | User is not authenticated (visitor). |
|---|---|
| Submit action | POST `/register` |
| Success | Account created with BCrypt-hashed password; redirect to `/login?registered`. |
| Failure | An error message is shown on the registration page; no account is created. |

---

## 5. Data Model

### 5.1 Entities

```mermaid
erDiagram
    USERS ||--o{ SERVICE_REQUESTS : "creates (requester)"
    USERS |o--o{ SERVICE_REQUESTS : "assigned (technician)"
    USERS |o--o{ AUDIT_LOGS : "performs"
    USERS ||--o{ NOTIFICATIONS : "receives"
    USERS ||--o{ COMMENTS : "writes"
    SERVICE_REQUESTS |o--o{ NOTIFICATIONS : "related request"
    SERVICE_REQUESTS ||--o{ COMMENTS : "contains"
```

**User** (`users`): id, username (unique), password (BCrypt), fullName, role, notificationEmail
(optional), emailNotificationsEnabled (null is treated as enabled).

**ServiceRequest** (`service_requests`): id, version (non-null BIGINT, initially 0), category, description (max 255 characters), status, priority, slaStatus,
slaDeadline, slaStartedAt, resolutionNotes, reopenCount, createdAt, updatedAt, resolvedAt, closedAt, requester (User),
assignedTechnician (User).

**AuditLog** (`audit_logs`): id, action, entityType, entityId, oldValue, newValue, details,
performedBy (User), performedAt. Linked to requests via entityType and entityId, not a foreign key.

**Notification** (`notifications`): id, type (NotificationType), title, message, read (boolean),
readAt, createdAt, recipient (User), relatedRequest (ServiceRequest).

**Comment** (`comments`): id, content (TEXT), internal (boolean), createdAt, updatedAt,
author (User), serviceRequest (ServiceRequest).

### 5.2 Relationships
- A User can open many ServiceRequests (requester).
- A technician can be assigned to many ServiceRequests (assignedTechnician).
- An AuditLog is produced by a User (performedBy).
- A User can receive many Notifications (recipient).
- A ServiceRequest can be associated with many Notifications (relatedRequest).
- A User can write many Comments (author).
- A ServiceRequest can contain many Comments.

### 5.3 Schema Management
The database schema is versioned with Flyway migrations (`src/main/resources/db/migration`, `V1__baseline_schema.sql`, `V2__add_reopen_count.sql`, `V3__add_role_changed_audit_action.sql`, `V4__add_sla_start_and_priority_changed.sql`, `V5__add_request_version.sql`). V5 adds the non-null version column with default 0 for existing and new rows; JPA increments it when a request changes.
Hibernate does not modify the schema; it only validates that entities match the schema (`ddl-auto=validate`).
Demo users are loaded via a separate Flyway seed migration at `db/seed/V1_1__seed_demo_users.sql`; this can be disabled in production
by setting `FLYWAY_LOCATIONS=classpath:db/migration`. Tests also build the schema using the same migrations.

---

## 6. Non-Functional Requirements

| ID | Category | Requirement |
|---|---|---|
| NFR-01 | Security | Passwords shall not be stored in plain text (BCrypt). |
| NFR-02 | Security | Unauthorized roles shall not be able to access protected pages. |
| NFR-03 | Security | In production, database passwords shall be provided separately from code (environment variables). |
| NFR-04 | Portability | The system shall start with a single command: `docker compose up --build`. |
| NFR-05 | Testability | Unit and integration tests shall run with H2 database; JaCoCo line coverage shall be at least 80%. |
| NFR-06 | Continuity | CI (build + test) shall run automatically on every push and PR. |
| NFR-07 | Maintainability | Code shall be layered (controller, service, repository, model). |
| NFR-08 | Auditability | All status changes shall be traceable via audit log. |
| NFR-09 | Usability | The UI shall be responsive (mobile-friendly) and shall not overflow horizontally. |
| NFR-10 | Privacy | Email notifications shall not contain sensitive request details; SMTP credentials shall be provided via environment variables. |
| NFR-11 | Maintainability | Schema changes shall only be made through versioned Flyway migrations. |
| NFR-12 | Security | All POST requests shall require a CSRF token. |
| NFR-13 | Security | Templates shall display user input with escaping; additionally, script tags, event handlers, and `javascript:` expressions in request parameters shall be sanitized. |
| NFR-14 | Security | Responses shall include `X-Content-Type-Options`, `X-Frame-Options`, `X-XSS-Protection`, and HSTS headers over HTTPS. |
| NFR-15 | Security | An IP address shall be able to make at most 100 requests and 10 sign-in attempts per minute; excess shall receive 429. Style sheets and scripts are not counted. The `X-Forwarded-For` header shall count only when the request comes from a configured proxy. |
| NFR-16 | Security | A user shall be able to have at most 3 concurrent sessions. |
| NFR-17 | Security | Code, dependencies, Docker image, and git history shall be automatically scanned on every push to `main` and weekly. |
| NFR-18 | Performance | With 1,000-request test data, p95 of paginated queries shall be below 500 ms and each query shall run at most 4 SQL statements. |
| NFR-19 | Accessibility | The UI shall comply with WCAG 2.1 AA rules (zero violations in axe-core scan). |
| NFR-20 | Compatibility | The UI shall work in Chromium, Firefox, and WebKit engines, on both desktop and mobile. |
| NFR-21 | Observability | System health, request metrics, and request counts shall be externally monitorable. |

---

## 7. System Architecture

### 7.1 Layered Architecture

```mermaid
graph TB
    B["Web Browser"]

    subgraph APP["Spring Boot Application"]
        subgraph FIL["Request Pipeline"]
            F1["RequestIdListener<br/>AccessLogFilter"] --> F2["RateLimitFilter"] --> F3["Spring Security<br/>session, role, CSRF"] --> F4["XssFilter"]
        end
        subgraph WEB["Presentation: Controller + Thymeleaf"]
            C1["AuthController<br/>ProfileController"]
            C2["DashboardController<br/>ServiceRequestController"]
            C3["NotificationController"]
            C4["ReportController<br/>UserManagementController"]
        end
        subgraph SVC["Business Logic: Service"]
            S1["UserService"]
            S2["ServiceRequestService<br/>StatusTransitionService<br/>SlaService"]
            S3["CommentService<br/>NotificationService"]
            S4["ReportingService<br/>EscalationService"]
            S5["AuditLogService"]
        end
        SCH["SlaNotificationScheduler"]
        ML["NotificationEmailService"]
        REPO["Data Access: Spring Data JPA Repository"]
        ACT["Actuator :8081<br/>HelpdeskMetrics"]
    end

    DB[("PostgreSQL 16<br/>H2 in tests")]
    SMTP["SMTP Server<br/>(optional)"]

    B -->|HTTP :8080| FIL
    FIL --> WEB
    WEB --> SVC
    SCH -->|60 sec| S2
    S3 -.->|post-commit event| ML
    ML --> SMTP
    SVC --> REPO
    ACT --> REPO
    REPO --> DB
```

| Layer | Responsibility |
|---|---|
| Presentation | Receives form data, calls services, generates HTML. |
| Business Logic | State machine, SLA, escalation, notification, reporting, and audit rules. Transaction boundary is here. |
| Data Access | JPA repositories; pagination and filter queries. |
| Schema | Flyway migrations; Hibernate only validates. |

### 7.2 Example Flow: Status Change

```mermaid
sequenceDiagram
    actor K as Technician
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant V as StatusTransitionService
    participant L as SlaService
    participant A as AuditLogService
    participant N as NotificationService
    participant E as NotificationEmailService

    K->>C: POST /requests/{id}/status (RESOLVED)
    C->>S: changeStatus(id, RESOLVED, role, user)
    S->>V: validateTransition(IN_PROGRESS, RESOLVED, role)
    S->>V: validateActor(request, RESOLVED, user)
    alt Invalid transition or user not involved
        V-->>S: error
        S-->>C: error
        C-->>K: 302 /requests/{id} with error message
    else Valid
        S->>L: evaluateSlaStatus(request, now)
        L-->>S: MET or BREACHED
        S->>A: log(STATUS_CHANGED)
        S->>N: notifyStatusChange(...)
        S-->>C: updated request
        N-->>E: post-commit email event (if email is enabled)
        C-->>K: 302 /requests/{id} with success message
    end
```

### 7.3 Deployment Architecture

```mermaid
graph LR
    U["Browser"] -->|:8080| APP
    subgraph HOST["Docker Host (Docker Compose)"]
        APP["app<br/>Spring Boot, Java 17"]
        DB[("db<br/>PostgreSQL 16")]
        PR["prometheus<br/>127.0.0.1:9090"]
        GR["grafana<br/>127.0.0.1:3000"]
        APP -->|JDBC :5432| DB
        PR -->|metrics :8081| APP
        GR --> PR
    end
    APP -.->|optional| SM["SMTP"]
```

- `prometheus` and `grafana` run only with `COMPOSE_PROFILES=monitoring`.
- Production settings (`docker-compose.prod.yml`) close the database port and Swagger interface, do not load demo users, and require a strong database password.
- Installation steps are in [deployment.md](deployment.md).

### 7.4 CI/CD

| Workflow | Trigger | Steps |
|---|---|---|
| CI Pipeline | `main` / `develop` push, PR to `main` | Build, tests, JaCoCo report, Docker image check, start with Docker Compose (update with existing data, request lifecycle, browser tests) |
| Security Scan | Same trigger plus every Monday at 06:00 | Gitleaks (secret leak), CodeQL (code), Trivy (Dockerfile, image, dependencies) |

---

## 8. Test Report

**Week 6 regression update:** the [English test report](week6-regression-report.md) records a new verified baseline (179 tests), the failing regression tests, and the final 187 passing tests as of 28 December. The following historical results retain their original scope and revision.

### 8.1 Current Results (30 December 2026)

| Metric | Result | Target |
|---|---|---|
| Maven tests | **278 tests, all passed** | All passed |
| Line coverage (JaCoCo) | **95.1% (1268 of 1333 lines)** | 80% |
| Branch coverage (JaCoCo) | **85.8% (400 of 466 branches)** | No target defined |
| Browser tests in CI (Chromium, Firefox, mobile Chrome) | **50 passed**, 4 skipped | All passed |
| Request lifecycle against the Docker setup | **All checks passed** | All passed |
| CRITICAL findings without an accepted reason | **0** | 0 |

Source: [CI run 52813301450](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52813301450). WebKit is tested by hand; the last run was in Week 5.

### 8.1.1 Results of Version 1.0 (28 December 2026)

Sections 8.1.1 to 8.4 describe commit `0e5869a` and are kept for comparison.


| Metric | Result | Target |
|---|---|---|
| Maven tests | **173 tests, 173 passed**, 0 failures, 0 skipped | All passed |
| Line coverage (JaCoCo) | **93.7%** (990 / 1,057) | 80% |
| Branch coverage (JaCoCo) | **81.8%** (239 / 292) | No target defined |
| Browser tests (Playwright) | **78 passed**, 0 failures, 2 skipped | All passed |
| axe-core accessibility violations | **0** | 0 |
| CI Pipeline | **Green** | Green |

**Sources:** The Maven result for commit `0e5869a` is the same both in GitHub Actions
([CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/51800433649), 25 December) and in a
separate run on 28 December (`mvn -B clean verify`, Java 17). Coverage and performance values are from
the 28 December run. Playwright and axe results are from the
[Week 5 report](week5-ui-accessibility-report.md) and were not re-run for this version.
At that time Playwright tests did not run in CI.

### 8.2 Test Distribution

| Area | Test Classes | Tests |
|---|---|---:|
| State machine | RequestStatusTest, StatusTransitionServiceTest | 21 |
| Request management | ServiceRequestServiceTest, ServiceRequestWorkflowIntegrationTest, DashboardPaginationTest | 22 |
| SLA and escalation | SlaServiceTest, EscalationServiceTest | 25 |
| Reporting | ReportingServiceTest | 13 |
| Audit log | AuditLogServiceTest, AuditLogIntegrationTest | 5 |
| Notification and email | NotificationServiceTest, NotificationIntegrationTest | 16 |
| Comment and internal note | CommentServiceTest | 13 |
| User, registration, profile | UserServiceTest, AuthControllerTest, ProfileIntegrationTest | 18 |
| Security | SecurityIntegrationTest, XssFilterTest, RateLimitFilterTest | 15 |
| UI accessibility | UiAccessibilityTest | 8 |
| API documentation | OpenApiDocsTest, OpenApiDisabledTest | 6 |
| Monitoring and logging | MonitoringIntegrationTest | 7 |
| Data access and performance | ServiceRequestRepositoryTest, ServiceRequestPerformanceTest | 4 |
| **Total** | **25 classes** | **173** |

### 8.3 Coverage (by package)

| Package | Line Coverage |
|---|---:|
| `controller` | 95.3% |
| `model` | 94.3% |
| `service` | 93.6% |
| `config` | 92.7% |
| `monitoring` | 92.6% |
| `exception` | 100% |

### 8.4 Performance

With 1,000-request H2 data, after 5 warmup queries, 30 measurements:

| Query | p95 | Limit | Max SQL |
|---|---:|---:|---:|
| List filtered by status and priority | 3.7 ms | 500 ms | 4 |
| Technician's request list | 10.8 ms | 500 ms | 4 |

These values measure the query only on an in-memory database; this is not a PostgreSQL or concurrent user load test.

### 8.5 Security Scans (28 December 2026)

| Tool | Result |
|---|---|
| Gitleaks | 43 commits scanned, no leaks |
| CodeQL | Scan completed; findings are in the GitHub Security tab and not evaluated in this report |
| Trivy (Dockerfile) | No HIGH / CRITICAL findings |
| Trivy (image) | **21 CRITICAL findings**, all in the application's Java dependencies (Tomcat, Spring, Thymeleaf, PostgreSQL driver). Reported only at that time (Section 9, item 11) |

**After the upgrade (30 December 2026, KAN-48):** 5 CRITICAL findings (4 CVEs) instead of 21. They have free fixes only in
Spring Boot 4 and Spring Framework 7, and none of them affects this application. The reasons are in `.trivyignore.yaml`.
Any other CRITICAL finding now fails the security scan.

### 8.6 Resolved Bugs

| Bug | Fix |
|---|---|
| 23 Dec: 5 tests in `XssFilterTest` and `RateLimitFilterTest` failed due to missing `testuser` in the database; CI was red for four runs. | User setup was added to the tests (`2e1415d`, 24 Dec). CI has been green since. |
| Report page threw a Thymeleaf error when status counts were populated. | Expression was fixed (`82856ff`). |
| Logout link in the menu returned 404, session remained active. | Logout was converted to a POST form (`e676bbd`). |

### 8.7 Out of Scope

- Load and concurrency tests were not performed.
- The Maven tests use H2. PostgreSQL is covered by the lifecycle and browser tests in CI.
- Sending email to a real SMTP server was not tested during the preparation of this report.

### 8.8 Traceability

| Requirements | Implemented by | Verified by |
|---|---|---|
| FR-01 – FR-09 | SecurityConfig, AuthController, UserManagementController, FirstManagerInitializer, UserService | SecurityIntegrationTest, AuthControllerTest, UserServiceTest, AccountRolesIntegrationTest, FirstManagerTest, Playwright (logout) |
| FR-10 – FR-15 | ServiceRequestController, DashboardController, ServiceRequestService | ServiceRequestServiceTest, ServiceRequestWorkflowIntegrationTest, DashboardPaginationTest |
| FR-20 – FR-24 | RequestStatus, StatusTransitionService | RequestStatusTest, StatusTransitionServiceTest, RequestAccessIntegrationTest |
| FR-25 | ServiceRequest, ServiceRequestService, ServiceRequestController, request-detail.html, V5 Flyway migration | ConcurrentEditTest (5 tests); AI-assisted two-browser H2 check; CI PostgreSQL existing-data update |
| FR-30, FR-31 | ServiceRequestService | StatusTransitionServiceTest, ServiceRequestWorkflowIntegrationTest |
| FR-40 – FR-43 | SlaService, SlaNotificationScheduler | SlaServiceTest, NotificationIntegrationTest |
| FR-50 – FR-57 | EscalationService, ServiceRequestService | EscalationServiceTest, PriorityChangeTest |
| FR-60 | ServiceRequestService, DashboardController, `kanban.html` | UiAccessibilityTest, Playwright, Week6RegressionTest |
| FR-70 – FR-75 | ReportingService, ReportController | ReportingServiceTest, ServiceRequestWorkflowIntegrationTest |
| FR-80 – FR-82 | AuditLogService, ServiceRequestService | AuditLogServiceTest, AuditLogIntegrationTest, RoleChangeAuditTest, SlaBreachAuditTest |
| FR-90 – FR-97 | NotificationService, NotificationController | NotificationServiceTest, NotificationIntegrationTest, Week6RegressionTest |
| FR-100 – FR-105 | CommentService | CommentServiceTest |
| FR-110 – FR-115 | NotificationEmailService | NotificationIntegrationTest |
| FR-120 – FR-124 | ProfileController, UserService | ProfileIntegrationTest, UserServiceTest |
| FR-130, FR-131 | OpenApiConfig | OpenApiDocsTest, OpenApiDisabledTest |
| FR-140 – FR-145 | `monitoring` package | MonitoringIntegrationTest |
| FR-146 | `monitoring/` configuration | No automated test |

---

## 9. Known Limitations and Open Issues

Statuses are as of commit `77ec3e7` (30 December 2026). Item numbers are the same as in earlier versions.

**Priority recommendation:** Before production use, plan the move to Spring Boot 4 (item 11).

| # | Issue | Status | Description |
|---:|---|---|---|
| 1 | Status and resolution note authorization | Resolved | Status changes and resolution notes are limited to the assigned technician, the requester and the manager (FR-14, FR-23; KAN-35, RequestAccessIntegrationTest). |
| 2 | Schema management | Resolved | Flyway was added (Section 5.3). |
| 3 | Escalation trigger | Partially resolved | SLA refresh runs via a scheduled task. Priority escalation is triggered only by a manager manually. |
| 4 | Test coverage | Resolved | The 80% target is exceeded (Section 8.1). |
| 5 | Role selection at registration | Resolved | Every new account is an EMPLOYEE and the server checks the password length (FR-03). Managers give roles (FR-08), and the first manager comes from the settings (FR-09); KAN-37, AccountRolesIntegrationTest, FirstManagerTest. A role change takes effect at the next sign-in and is written to the audit log as ROLE_CHANGED (FR-80; KAN-46, RoleChangeAuditTest). |
| 6 | Request detail access | Resolved | Employees can open, comment on and see on the boards only their own requests (FR-12, FR-60; KAN-36, RequestAccessIntegrationTest). |
| 7 | Initial data | Resolved | Demo users are loaded via Flyway seed migration. |
| 8 | Notification ownership | Resolved | Individual read and delete operations look up the notification by ID and authenticated recipient; regression tests verify that another user cannot mutate it. |
| 9 | REOPENED requests missing from boards | Resolved | Both boards render a dedicated reopened column; a regression test verifies that a reopened request remains visible until work resumes. |
| 10 | Rate limiting | Resolved | `RateLimitFilter` runs before Spring Security, counts sign-in attempts and trusts `X-Forwarded-For` only from configured proxies (NFR-15; KAN-49, LoginRateLimitTest). The counters are kept in memory, so a restart resets them. |
| 11 | Outdated dependencies | Partially resolved | Upgraded to Spring Boot 3.5.16, the last free 3.x release, with Tomcat 10.1.63: 21 CRITICAL findings became 5, none of which affects the application (Section 8.5). Spring Boot 3.5 no longer gets free updates, so a move to Spring Boot 4 is needed for long-term use. |
| 12 | Unused record types | **Open** | The addition of a resolution note is not written to the audit log (RESOLUTION_ADDED). SLA_BREACHED is written since version 1.12 (KAN-46), but not for breaches from before its installation. No notification is generated for new requests (REQUEST_CREATED). |
| 13 | Filtering and caching | **Open** | The filter query is ready but not connected to the UI. The caching planned in KAN-24 is deferred (KAN-39): the paginated queries stay far below the 500 ms limit (Section 8.4), and a cache could show an outdated status. |
| 14 | Cycle time definition | **Open** | The code calculates cycle time from creation time, not from the start of work. This differs from the common Kanban definition and includes waiting time. |
| 15 | SLA after escalation | Resolved | The SLA status follows the deadline, not the duration of the current priority. Managers decide about the deadline when they change a priority (FR-42, FR-57; KAN-46, PriorityChangeTest). |
| 16 | First response deadline | **Deferred** | The course topic names response deadlines. The system measures only the time to resolution. A first response deadline needs a definition of "response", new data and new tests, and the release was two days away when the team decided (KAN-38, CR-11). The client role-player said that it would be nicer to have it. |

---

## 10. Revision History

| Version | Date | Description |
|---|---|---|
| 0.1 | 11 December 2026 | Initial draft (Week 3), extracted from existing code |
| 0.2 | 16 December 2026 | Week 4 features added: notification system, comment/note system, Notification and Comment entities |
| 0.3 | 17 December 2026 | Email notifications (FR-110–115) and user profile (FR-120–124, KAN-23) added; scheduled SLA refresh (FR-43, FR-97); email fields added to User entity and Flyway schema management (4.3); NFR-10, NFR-11; open issues updated against code (2 and 7 resolved, 3 partially, 8 new) |
| 0.4 | 22 December 2026 | API documentation (FR-130, FR-131, KAN-27) added |
| 1.0 | 28 December 2026 | Final version (KAN-32): use case model (Section 3), architecture diagrams (Section 7), and test report (Section 8) added; Week 5 outputs processed (FR-07, FR-15, FR-56, FR-140–146, NFR-12–21); requirements cross-referenced with code and **Partial** matches marked; old Sections 3-8 renumbered to 4-10; open issues updated (4 resolved, 9-15 new) |
| 1.1 | 29 December 2026 | English translation; updated to reflect TDD fixes: resolution notes required before RESOLVED (FR-14), reopen limit of 3 (FR-21), MANAGER role blocked at registration (FR-03, item 5 fixed); V2 migration (reopenCount) noted in Section 5.1 and 5.3 |
| 1.2 | 29 December 2026 | Added stakeholder analysis (Section 1.6), elicitation techniques (Section 1.7), acceptance criteria in Given–When–Then format (Section 3.4), user requirements UR-01–UR-06 (Section 3.5), extended requirement attributes (Section 4.16), SLA decision table (Section 4.17), form-based specifications for Create Request and Register (Section 4.18) |
| 1.3 | 30 December 2026 | Access rules (KAN-35, KAN-36): FR-12, FR-14, FR-23, FR-60, FR-100 and UC10–UC12 changed; open issues 1 and 6 resolved |
| 1.4 | 30 December 2026 | Registration and roles (KAN-37): FR-03 changed, FR-08, FR-09 and UC19 added; open issue 5 resolved |
| 1.5 | 30 December 2026 | Dependency upgrade (KAN-48): technology versions, Section 8.5 and open issue 11 updated |
| 1.6 | 30 December 2026 | Role change audit (KAN-46): ROLE_CHANGED added to FR-80; V3 migration listed in Section 5.3; RoleChangeAuditTest added to the test report; open issue 5 updated |
| 1.7 | 30 December 2026 | Manual priority change (KAN-46): FR-57 and UC20 added, FR-42 and FR-80 changed; V4 migration listed in Section 5.3; open issue 15 resolved |
| 1.8 | 30 December 2026 | Sign-in limit (KAN-49): NFR-15 changed; open issue 10 resolved |
| 1.8.1 | 30 December 2026 | Corrections (KAN-40): interviews and observations without a record removed (Sections 1.6, 1.7, 3.5, 4.16); current test results; order of the filters; deferral of caching (item 13) and the first response deadline (item 16) |
| 1.10 | 30 December 2026 | Concurrent status edits (KAN-46): FR-25, request version field, V5 migration and test traceability added (CR-10). |
| 1.11 | 30 December 2026 | Client feedback (KAN-45, CR-12): after 3 reopenings a manager can reopen a request (FR-21, UC10, UR-06, AC-05). Version 1.9 is reserved for an open TDD cycle. |
| 1.12 | 30 December 2026 | SLA breach in the audit log (KAN-46, CR-09): FR-80 and open issue 12 changed; SlaBreachAuditTest added; current test results. Version 1.9 was not used. |
| 1.13 | 30 December 2026 | Turkish names for statuses, priorities, categories and roles, and pages for errors (KAN-50); current test results |
