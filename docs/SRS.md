# Software Requirements Specification (SRS)

**Project:** IT Help Desk & Service Request Workflow
**Version:** 1.2
**Date:** 29 December 2026
**Course:** Software Engineering — Fall 2026, Manisa Celal Bayar University, Computer Engineering
**Team:** Group 4 / Team 37
**Prepared by:** Ruhi Ensar Baştopçu (Documentation Engineer); English version 1.1 by Mehmet Usta
**Jira:** KAN-32, KAN-40

> Version 1.0 was written against commit `0e5869a` (25 December 2026). Version 1.2 extends the
> English version 1.1 and describes the workflow, access and registration rules of [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10) (KAN-33 – KAN-38)
> as of commit `003d3ce`, which are not on `main` until it is merged.
> The requirements define the intended behavior. Where the code does not fully meet a requirement, its status is
> **Partial** and refers to an item in section 9.

## Contents

1. [Introduction](#1-introduction)
2. [Overall Description](#2-overall-description)
3. [Use Case Model](#3-use-case-model)
4. [Functional Requirements](#4-functional-requirements)
5. [Data Model](#5-data-model)
6. [Non-Functional Requirements](#6-non-functional-requirements)
7. [System Architecture](#7-system-architecture)
8. [Test Report and Defect Log](#8-test-report-and-defect-log)
9. [Known Limitations and Open Points](#9-known-limitations-and-open-points)
10. [Revision History](#10-revision-history)

---

## 1. Introduction

### 1.1 Purpose
This document defines the functional and non-functional requirements, the architecture and the test results of the
IT Help Desk system. Intended readers: the development team, the course assessors and anyone who takes over the system.

### 1.2 Scope
The system is a web application in which the employees of an organization create IT support requests (hardware, software,
access, network), technicians process them, and managers follow the workflow with SLA tracking and reports.

**Core workflow (minimum viable product):** create a request, assign a technician, start work, resolve with a note, and
confirm (close) or reopen. SLA tracking and priority escalation support this workflow.

**Out of scope:** more than one organization in one installation, asset inventory, automatic diagnosis, single sign-on,
file attachments, a mobile application and a JSON REST API.

**Optional, not needed for the core workflow:** email notifications (off by default; Topic 4 of the course guide suggests
deferring external email) and the Prometheus and Grafana services.

**Deferred:** caching (KAN-39) and a filter form for request lists (section 9, item 13).

### 1.3 Definitions
| Term | Description |
|---|---|
| Service request | An IT support record opened by an employee |
| SLA | The time commitment within which a request must be resolved, depending on its priority |
| First response | The first visible reaction of the support staff (FR-45) |
| WIP | Number of work items in progress at the same time (Work In Progress) |
| Cycle time | In this system: time from the creation of a request to its resolution (`resolvedAt`) (see section 9, item 14) |
| Lead time | In this system: time from the creation of a request to its closing (`closedAt`) |
| Escalation | Raising the priority of a request by one level according to its SLA status |
| Audit log | Record of important operations; the application has no function to edit or delete it |
| Internal note | A comment that only the TECHNICIAN and MANAGER roles can see |

These measures describe the support requests in the product. The team's own Kanban measures are not part of this document.

### 1.4 Technology
| Area | Technology |
|---|---|
| Application | Java 17, Spring Boot 3.2.1, Spring Security, Spring Data JPA, Spring Mail, Thymeleaf |
| Database | PostgreSQL 16 (development and production), H2 (tests), Flyway |
| Documentation | springdoc-openapi 2.5.0 (Swagger UI) |
| Monitoring | Spring Boot Actuator, Micrometer, Prometheus, Grafana |
| Tests | JUnit 5, Mockito, MockMvc, JaCoCo, Playwright, axe-core |
| CI/CD | Maven, GitHub Actions, Docker / Docker Compose, Gitleaks, CodeQL, Trivy |

### 1.5 Related Documents
| Document | Content |
|---|---|
| [deployment.md](deployment.md) | Installation, production settings, monitoring |
| [api.md](api.md) | Use of Swagger / OpenAPI |
| [diagrams/](diagrams/) | Detailed UML diagrams. Where they conflict with this document, this document applies. |
| [week5-ui-accessibility-report.md](week5-ui-accessibility-report.md) | Accessibility and browser tests |
| [week6-regression-report.md](week6-regression-report.md) | Regression tests of 28 December |

---

## 2. Overall Description

### 2.1 Client and Stakeholders
The client is **simulated**: the IT unit of a university, as described in Topic 4 of the course guide. The unit wants one
place to receive support requests, clear responsibility for each request, and visibility of overdue work.

> The goals below come from the course topic and the team's analysis. [customer-feedback.md](customer-feedback.md)
> summarizes comments from demos in weeks 3 and 5. **No client interview or independent review of these requirements has been
> recorded as of this version** (section 9, item 16).

| Stakeholder | Uses the system? | Goal | Decision authority |
|---|---|---|---|
| Requester (employee) | Yes, EMPLOYEE | A quick solution and a visible status | Confirms or rejects a solution (FR-26) |
| Technician | Yes, TECHNICIAN | A clear work list and enough information | How a problem is solved |
| IT manager (client representative) | Yes, MANAGER | Fair distribution of work, kept SLAs | Assignment, escalation, roles; acceptance of requirements |
| System operator | Operates it | Simple installation, monitoring, recovery | Production settings |
| People who depend on the reported service | No | The network, device or access works again | None; represented by the requester |

**Conflicting expectations and how the rules resolve them**

| Conflict | Resolution |
|---|---|
| Every requester sees their own problem as urgent; the unit has limited capacity. | The requester chooses the initial priority. It is raised only by the SLA rules, when the manager runs the escalation (FR-50 – FR-55). |
| A technician wants to finish a request; the requester may not agree that it is solved. | The technician resolves with a note; only the requester or a manager closes or reopens (FR-26, FR-27). |
| A requester wants to reopen without limit; the manager needs reliable figures. | At most 3 reopenings, then a new request (FR-28). The value 3 is a team decision to be confirmed in the client review. |
| Technicians want to share diagnostic details; requesters should not see all of them. | Internal notes (FR-101, FR-102). |

### 2.2 User Roles
| Role | Permissions |
|---|---|
| **EMPLOYEE** | Creates requests; views, comments on, closes and reopens own requests only. Every new account has this role. |
| **TECHNICIAN** | Everything above for own requests; views and comments on all requests; starts, resolves and writes the resolution note only for requests assigned to them; writes internal notes. |
| **MANAGER** | Views all requests; assigns technicians; can perform every valid status change; opens the reports and audit log, runs the escalation and changes the roles of other users. |

### 2.3 Assumptions
- Users sign in with form-based authentication.
- All three roles can create requests.
- The system serves a single organization.
- The application produces HTML on the server and does not offer a JSON REST API.
- The application serves HTTP; if HTTPS is needed, a reverse proxy is placed in front of it.
- One application instance runs at a time: sessions and the rate limit are kept in memory.
- Development and tests use synthetic data only.

### 2.4 User Requirements
User requirements state what a stakeholder needs. The system requirements in section 4 refine them.

| ID | Requirement | Stakeholder | Refined by | Priority |
|---|---|---|---|---|
| UR-01 | An employee shall be able to report an IT problem with its type and urgency. | Requester | FR-10, FR-11 | M |
| UR-02 | An employee shall be able to follow the state of their requests, and only theirs. | Requester | FR-12, FR-13, FR-60, FR-90 | M |
| UR-03 | An employee shall be able to confirm a solution or reject it a limited number of times. | Requester | FR-21, FR-26, FR-28 | M |
| UR-04 | A technician shall be able to see the assigned work and record how it was solved. | Technician | FR-13, FR-14, FR-25, FR-27 | M |
| UR-05 | A manager shall be able to make one technician responsible for each request. | IT manager | FR-30, FR-31, FR-91 | M |
| UR-06 | A manager shall be able to recognize late or endangered requests and raise their priority. | IT manager | FR-40 – FR-45, FR-50 – FR-56 | M |
| UR-07 | A manager shall be able to measure workload, flow and SLA compliance. | IT manager | FR-70 – FR-75 | S |
| UR-08 | A manager shall be able to find out who changed a request, when and how. | IT manager | FR-24, FR-80 – FR-82 | M |
| UR-09 | People involved in a request shall be able to discuss it, with some notes for support staff only. | Requester, technician | FR-100 – FR-105 | S |
| UR-10 | An operator shall be able to install the system with the guide and see whether it works. | Operator | FR-140 – FR-146, NFR-03, NFR-04 | S |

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

An actor connected to a group can use every use case in that group. Rules that also depend on who opened a request or who is
assigned to it are in sections 4.3 and 4.17.

### 3.2 Use Case List

| Use case | Actor | Description | Requirement |
|---|---|---|---|
| UC1 Sign in / sign out | All | Opening and ending a session with user name and password | FR-01, FR-06, FR-07 |
| UC2 Register | Visitor | Creating a new account with the EMPLOYEE role | FR-03 |
| UC3 Create request | All | Opening a request with description, category and priority | FR-10, FR-11 |
| UC4 List requests | All | By role: own, assigned or all requests | FR-13, FR-15 |
| UC5 View request detail | All | Request information, SLA, comments, history; an employee only for own requests | FR-12 |
| UC6 Add / delete comment | All | Writing a comment; the author or a manager deletes it | FR-100, FR-104 |
| UC7 Manage notifications | All | Listing, marking as read, deleting, email address | FR-94, FR-115 |
| UC8 Manage profile | All | Full name, email preference and password | FR-120 – FR-124 |
| UC9 View Kanban board | All | Requests in columns by status | FR-60 |
| UC10 Close / reopen request | Requester, Manager | Moving a RESOLVED request to CLOSED or REOPENED | FR-21, FR-26, FR-28 |
| UC11 Start work / resolve | Assigned technician, Manager | The IN_PROGRESS and RESOLVED transitions | FR-21, FR-25, FR-27 |
| UC12 Add resolution note | Assigned technician, Manager | Describing the solution | FR-14 |
| UC13 Add internal note | Technician, Manager | A note the employee cannot see | FR-101, FR-102 |
| UC14 Assign technician | Manager | Assignment and reassignment | FR-30, FR-31 |
| UC15 View reports | Manager | KPIs, flow metrics, SLA compliance | FR-70 – FR-75 |
| UC16 View audit log | Manager | All operation records | FR-82 |
| UC17 Run escalation | Manager | Raising the priority of endangered requests | FR-50 – FR-55 |
| UC18 Refresh SLA statuses | Scheduler | Periodic SLA evaluation and warning notification | FR-43, FR-97 |
| UC19 Manage user roles | Manager | Giving other users the TECHNICIAN or MANAGER role | FR-09 |

### 3.3 Detailed Scenarios

**UC3: Create request**

| | |
|---|---|
| Precondition | The user has signed in. |
| Main flow | 1. The user opens the `/requests/new` form. 2. The user enters description, category and priority. 3. The system saves the request as OPEN and calculates the SLA and first response deadlines. 4. The system writes REQUEST_CREATED to the audit log. 5. The user returns to `/dashboard`. |
| Exceptions | 2a. The description is blank: an error is shown and nothing is saved. The form limits the description to 255 characters. |
| Final state | The request is in the owner's list and in the OPEN column of the board. |

**UC14 + UC11: Assign a technician and resolve the request**

| | |
|---|---|
| Precondition | The request is OPEN. |
| Main flow | 1. The manager selects a technician; the status does not change. 2. The technician and requester are notified. 3. The assigned technician moves the request to IN_PROGRESS. 4. The technician writes the resolution note and moves the request to RESOLVED. 5. The system sets the SLA result to MET or BREACHED and notifies both. |
| Exceptions | 1a. The user is not a manager, or the selected person is not a technician: rejected. 3a. The technician is not the assigned one, or the transition is invalid: an error is shown and nothing changes. 4a. There is no resolution note: RESOLVED is rejected and the request stays IN_PROGRESS. |
| Concurrent activity | If the manager reassigns the request while the first technician works on it, the next attempt of the first technician is rejected, because permission is checked against the current assignment. |
| Final state | The request is RESOLVED; the assignment, note and status changes are in the audit log. |

**UC10: Close or reopen the request**

| | |
|---|---|
| Precondition | The request is RESOLVED; the user is its requester or a manager. |
| Main flow | 1. The user checks the solution. 2. The user moves the request to CLOSED. 3. The system records the closing time. |
| Exceptions | 2a. The problem continues: the user moves the request to REOPENED. The resolution time and note are cleared, the old note stays in the audit log, and the request can go back to IN_PROGRESS. 2b. The request was already reopened 3 times: the fourth attempt is rejected, the request stays RESOLVED and the user opens a new request. 2c. A technician who is not the requester tries to close it: rejected. |
| Final state | CLOSED is final and cannot be undone. |

**UC17: Run escalation**

| | |
|---|---|
| Precondition | The user has the MANAGER role. |
| Main flow | 1. The manager starts the escalation on the reports page. 2. The system checks the unresolved requests. 3. For each request that matches a rule in DT-3, the priority rises by one level, an audit record is written and the people involved are notified. 4. The number of escalated requests is shown. |
| Exceptions | 3a. The request is already CRITICAL: the priority does not change; if its SLA is breached, it is listed as a manager alert. |
| Concurrent activity | The scheduled SLA refresh runs independently. The escalation uses the last stored SLA status, which is at most one refresh interval old (default 60 seconds). |

---

## 4. Functional Requirements

"Shall" marks a binding requirement. The tables in 4.1 – 4.15 give the statement and rationale of each requirement;
section 4.18 records its classification, source, priority, dependencies, status, version and verification.

### 4.1 Authentication and Authorization
| ID | Requirement | Rationale |
|---|---|---|
| FR-01 | The system shall provide form-based sign-in with a user name and password (`/login`). | Every rule below depends on knowing who acts. |
| FR-02 | Passwords shall be stored as BCrypt hashes. | A leaked database must not reveal passwords. |
| FR-03 | The system shall provide a registration page (`/register`). Every new account shall get the EMPLOYEE role, with no role choice; a request that names another role shall be rejected. The password shall have at least 8 characters, checked on the server. | Free role choice made every other permission rule ineffective (defect D-11). |
| FR-08 | If no MANAGER exists at startup and `HELPDESK_ADMIN_USERNAME` and `HELPDESK_ADMIN_PASSWORD` are set, the system shall create the first MANAGER account from them. An account that already has this name shall not be promoted, and a password shorter than 8 characters shall stop the startup. | After FR-03, nobody can register as a manager. Anyone can register a name, so a name alone must not give the role. |
| FR-09 | A MANAGER shall be able to change the role of other users on `/manager/users`, but not their own role. The open sessions of the changed user shall end. | Technician accounts must come from an accountable person; a manager must not lock themselves out. A session keeps the role it was opened with. |
| FR-04 | All pages except `/login`, `/register` and static resources (`/css`, `/js`, `/images`) shall require authentication. | Requests can contain internal information. |
| FR-05 | `/manager/**` shall be open only to the MANAGER role. | Reports and the audit log cover everyone's work. |
| FR-06 | After a successful sign-in the user shall be sent to `/dashboard`; after sign-out, to `/login?logout`. | One predictable starting point for every role. |
| FR-07 | Sign-out shall use a POST request that carries the CSRF token and shall end the session. | A GET link failed and left the session open (defect D-06). |

### 4.2 Request Management
| ID | Requirement | Rationale |
|---|---|---|
| FR-10 | A user shall be able to create a request with a description, a category (HARDWARE, SOFTWARE, ACCESS, NETWORK) and a priority (`/requests/new`). A blank description shall be rejected. | Classification is needed for triage, SLA and reports. |
| FR-11 | A new request shall start in the OPEN status and record its creator as `requester`. | The lifecycle and ownership rules need a defined start. |
| FR-12 | An EMPLOYEE shall be able to view the detail page, history and comments of their own requests only; TECHNICIAN and MANAGER can view all requests (`/requests/{id}`). | Descriptions can contain personal or internal information (defect D-12). |
| FR-13 | The home page shall list requests by role: own requests for EMPLOYEE, assigned requests for TECHNICIAN, all requests for MANAGER. Filtering by status, priority, category and SLA status shall also be offered. | Each role needs its own work queue. |
| FR-14 | Only the assigned technician or a MANAGER shall be able to write the resolution note (`/requests/{id}/resolve`). The note shall not be blank, and adding it shall be written to the audit log (RESOLUTION_ADDED). | The person responsible for the work describes the solution. |
| FR-15 | Request lists (default 10 per page, at most 50) and notifications (default 20) shall be paginated, newest first. | Lists must stay usable as data grows. |

### 4.3 State Machine (Workflow)
| ID | Requirement | Rationale |
|---|---|---|
| FR-20 | Request statuses shall be OPEN, IN_PROGRESS, RESOLVED, CLOSED and REOPENED. | A small, explicit lifecycle can be checked and reported. |
| FR-21 | Valid transitions shall be OPEN → IN_PROGRESS; IN_PROGRESS → RESOLVED; RESOLVED → CLOSED or REOPENED; REOPENED → IN_PROGRESS. CLOSED shall be the final status. | Work cannot be closed without passing through resolution. |
| FR-22 | An invalid transition shall be rejected, leave the request unchanged and show an error. | The user must know that nothing was changed. |
| FR-23 | The EMPLOYEE role shall not be able to move a request to IN_PROGRESS or RESOLVED. | Only support staff can state that work has started or is done. |
| FR-24 | Every status change shall be written to the audit log. | Disputes about a request need a history. |
| FR-25 | Only the assigned technician or a MANAGER shall move a request to IN_PROGRESS or RESOLVED. | Work must be started and finished by the person responsible for it (defect D-10). |
| FR-26 | Only the requester or a MANAGER shall move a request to CLOSED or REOPENED. | The person who reported the problem confirms the solution, not the person who wrote it. |
| FR-27 | A request shall not become RESOLVED without a resolution note. Reopening shall clear the note and keep the old text in the audit log, so the next resolution needs a new note. | Topic 4 requires a resolution criterion. |
| FR-28 | A request shall be reopened at most 3 times. A fourth attempt shall be rejected for every role, including MANAGER; the request stays RESOLVED and a new request is needed. | Topic 4 requires a reopening limit; a problem that keeps returning needs a new analysis. |

```
OPEN ──► IN_PROGRESS ──► RESOLVED ──► CLOSED
              ▲              │
              │              ▼
              └──────── REOPENED   (at most 3 times)
```

Decision table DT-1 (section 4.17) combines these rules.

### 4.4 Technician Assignment
| ID | Requirement | Rationale |
|---|---|---|
| FR-30 | Only the MANAGER role shall assign or reassign a technician, and only a user with the TECHNICIAN role can be assigned (`/requests/{id}/assign`). Assignment shall not change the status. | One role is accountable for distributing work. |
| FR-31 | Every assignment shall be written to the audit log (TECHNICIAN_ASSIGNED). | Shows who was responsible and when. |

### 4.5 SLA Tracking
| ID | Requirement | Rationale |
|---|---|---|
| FR-40 | The SLA duration shall depend on priority: CRITICAL 4 hours, HIGH 8 hours, MEDIUM 24 hours, LOW 72 hours, counted in calendar time. | Urgent problems need an earlier deadline. |
| FR-41 | The SLA deadline shall be the creation time plus the duration for the priority. | Gives every request one verifiable due time. |
| FR-42 | The SLA status shall be ON_TRACK, AT_RISK, BREACHED or MET, as defined in decision table DT-2. | Staff need a warning before the deadline, not only after it. |
| FR-43 | The system shall refresh the SLA status of unresolved requests (OPEN, IN_PROGRESS, REOPENED) with a scheduled task (default every 60 seconds, `helpdesk.sla.refresh-ms`). | A status that changes only on page load would hide a breach. |
| FR-44 | The first response deadline shall depend on priority: CRITICAL 30 minutes, HIGH 1 hour, MEDIUM 4 hours, LOW 8 hours after creation. | Topic 4 requires response deadlines; the SLA above covers only the resolution. |
| FR-45 | The first response shall be the move to IN_PROGRESS or the first public comment by a TECHNICIAN or MANAGER who is not the requester, whichever comes first. It is MET up to and including the deadline and BREACHED after it. Requests created before the rule shall have no value. | An internal note is invisible to the requester and is not a response. |

### 4.6 Priority Escalation
| ID | Requirement | Rationale |
|---|---|---|
| FR-50 | The priority of a request that is AT_RISK and has no technician shall be raised by one level. | Nobody is working on it and the deadline is near. |
| FR-51 | The priority of a BREACHED request shall be raised by one level. | A missed deadline must become more visible. |
| FR-52 | The priority order shall be LOW → MEDIUM → HIGH → CRITICAL; CRITICAL stays the same. | Defines "one level" and the upper boundary. |
| FR-53 | RESOLVED and CLOSED requests shall not be escalated. | No work remains to be prioritized. |
| FR-54 | Every escalation shall be written to the audit log (PRIORITY_ESCALATED) with the old and new priority and the reason. | A changed priority must be explainable. |
| FR-55 | A MANAGER shall be able to run the escalation check by hand (`POST /manager/reports/escalation/run`). | The manager decides when priorities change. |
| FR-56 | CRITICAL requests with a breached SLA shall be listed as a manager alert on the reports page. | Escalation has no higher level, so a person must act. |

### 4.7 Kanban Board
| ID | Requirement | Rationale |
|---|---|---|
| FR-60 | The system shall show requests on a Kanban board in one column per status, including REOPENED (`/dashboard`, `/kanban`). An EMPLOYEE shall see only their own requests on the board. | Shows the state of the work at a glance. |

### 4.8 Reporting (MANAGER)
| ID | Requirement | Rationale |
|---|---|---|
| FR-70 | Cycle time and lead time shall be calculated (per request and on average). | Basic flow measures for the support process. |
| FR-71 | Work item age, throughput (for a date range) and current WIP shall be calculated. | Shows whether work is piling up. |
| FR-72 | Requests shall be counted and shown by status, priority and category. | Shows where the demand comes from. |
| FR-73 | The SLA compliance rate and the number of SLA breaches shall be shown. | Shows whether the service commitment is kept. |
| FR-74 | The number of unresolved requests per technician shall be shown. | Supports fair assignment. |
| FR-75 | The reports page (`/manager/reports`) shall give a summary with KPI cards. | One page for the manager's overview. |

### 4.9 Audit Log
| ID | Requirement | Rationale |
|---|---|---|
| FR-80 | Record types shall be REQUEST_CREATED, STATUS_CHANGED, TECHNICIAN_ASSIGNED, PRIORITY_ESCALATED, RESOLUTION_ADDED, SLA_BREACHED, REQUEST_REOPENED and COMMENT_ADDED. | Fixed types can be tested and filtered. |
| FR-81 | Every record shall contain the user who acted, the time, the entity type and ID, and the old and new value. | A record without these cannot answer who did what. |
| FR-82 | A MANAGER shall be able to view the audit records (`/manager/reports/audit`). | The records are useful only if they can be read. |

### 4.10 Notification System (KAN-20)
| ID | Requirement | Rationale |
|---|---|---|
| FR-90 | A status change shall create an in-app notification for the requester and the assigned technician. | Both sides are waiting for the change. |
| FR-91 | An assignment shall create a notification for both the technician and the requester. | The technician has new work; the requester learns who handles it. |
| FR-92 | An SLA warning and an SLA breach shall create a notification for the assigned technician. | The technician can still act. |
| FR-93 | A priority escalation shall create a notification for the assigned technician and the requester. | The order of work has changed. |
| FR-94 | A user shall be able to list, mark as read and delete notifications (`/notifications`), but only their own. | Another user's notification must not be changed (defect D-08). |
| FR-95 | The number of unread notifications shall be shown as a badge in the menu on every page. | New events must be noticed without opening the list. |
| FR-96 | Notification types shall be STATUS_CHANGED, TECHNICIAN_ASSIGNED, SLA_WARNING, SLA_BREACHED, COMMENT_ADDED, REQUEST_CREATED and PRIORITY_ESCALATED. | Fixed types can be tested and formatted. |
| FR-97 | When the SLA status becomes AT_RISK or BREACHED, the notification shall be created during the scheduled SLA refresh, once per change. | Warnings must not depend on a user opening a page, and must not repeat every minute. |

### 4.11 Comments and Internal Notes (KAN-22)
| ID | Requirement | Rationale |
|---|---|---|
| FR-100 | Users shall be able to add comments on the request detail page, but an EMPLOYEE only on their own requests. | Questions and answers stay with the request. |
| FR-101 | TECHNICIAN and MANAGER shall be able to create internal notes; EMPLOYEE shall not. | Support staff need to exchange diagnostic details. |
| FR-102 | Internal notes shall be visible only to TECHNICIAN and MANAGER. | They can contain details not meant for the requester. |
| FR-103 | A comment shall create a notification for the requester and the assigned technician, except its author; an internal note, only for the technician. | A question in a comment needs an answer. |
| FR-104 | Only the author or a MANAGER shall be able to delete a comment. | Protects the discussion from unrelated users. |
| FR-105 | Every added comment shall be written to the audit log (COMMENT_ADDED). | The history stays complete even if a comment is deleted. |

### 4.12 Email Notifications (KAN-21, optional)
| ID | Requirement | Rationale |
|---|---|---|
| FR-110 | When an in-app notification is created and the recipient has a notification address and has email turned on, an email shall be sent for the same event (Spring Mail). | Users are not always signed in. |
| FR-111 | The email shall be sent only after the database transaction has committed. | Nobody should be told about a change that was rolled back. |
| FR-112 | The email shall contain only the event type and the request number, not the description or comments. | Email leaves the system and may be read by others. |
| FR-113 | An email failure shall not affect the operation in the application; it shall only be logged. | An optional channel must not block the main workflow. |
| FR-114 | Email shall be off by default and turned on with `HELPDESK_MAIL_ENABLED=true` and a sender address. SMTP settings shall come from environment variables. | Topic 4 recommends deferring external email, so the core must work without it. |
| FR-115 | A user shall be able to save a notification email address on `/notifications`, or remove it by leaving it empty. | The user controls whether email is sent. |

### 4.13 User Profile (KAN-23)
| ID | Requirement | Rationale |
|---|---|---|
| FR-120 | A signed-in user shall be able to view their own profile (`/profile`). | Users need to check their own data. |
| FR-121 | The user shall be able to update the full name, notification email address and email preference. The full name shall not be blank (at most 100 characters); the email shall have a valid format (at most 254 characters). | Names appear in assignments and comments, so they must stay correct. |
| FR-122 | The user shall be able to change the password. The current password shall be verified; the new one shall have at least 8 characters, match its repetition and differ from the current one. | Prevents a change by someone who finds an open session. |
| FR-123 | Turning email off shall not affect in-app notifications. An empty preference (accounts older than the feature) shall count as on. | Keeps the behavior of existing accounts. |
| FR-124 | The user shall not be able to change their own role or user name on the profile page. | Prevents self-promotion. |

### 4.14 API Documentation (KAN-27)
| ID | Requirement | Rationale |
|---|---|---|
| FR-130 | All HTTP endpoints shall be documented in OpenAPI format and shown in Swagger UI (`/swagger-ui.html`, `/v3/api-docs`). | New team members and reviewers can find every endpoint. |
| FR-131 | The API documentation shall be open only to signed-in users and off in production (`API_DOCS_ENABLED`). | The endpoint list helps an attacker. |

### 4.15 Monitoring and Logging
| ID | Requirement | Rationale |
|---|---|---|
| FR-140 | The application shall provide a readiness check that includes the database connection (`/actuator/health/readiness`). | The operator and Docker need to know whether it can serve users. |
| FR-141 | HTTP requests and request counts by status and SLA shall be published in Prometheus format (`/actuator/prometheus`). | Trends are visible without querying the database. |
| FR-142 | Actuator shall run on a separate port (8081) that is not published. | It requires no sign-in. |
| FR-143 | Every request shall get an ID, shown in the `X-Request-Id` header and in the log lines. | Links a user's error report to the log. |
| FR-144 | The method, path, status code and duration of every request shall be logged; query parameters and form fields shall not. | Helps diagnosis without exposing personal data. |
| FR-145 | Successful and failed sign-ins shall be logged; the user name shall not be written for a failed one. | A password may be typed into the user name field by mistake. |
| FR-146 | The optional Prometheus and Grafana services shall show alerts for an unreachable application, a high error rate and an SLA breach. | The operator learns about a problem before users report it. |

### 4.16 Form-Based Specifications

**FS-1: Change request status** (FR-21 – FR-28)

| Field | Specification |
|---|---|
| Function | Move a request from its current status to a requested status. |
| Inputs | Request ID, target status, signed-in user |
| Source of inputs | Form on the request detail page (`POST /requests/{id}/status`); user from the session |
| Outputs | Updated request, or an error message with no change |
| Destination | Database; request detail page; audit log; notifications of requester and assigned technician |
| Action | 1. Load the request. 2. Check that the transition is valid (FR-21). 3. Check the user against DT-1. 4. For RESOLVED, check that a resolution note exists. For REOPENED, check that the request was reopened fewer than 3 times. 5. Save the new status. 6. Write the audit record and create the notifications. |
| Requires | An existing request, a signed-in user, the current time |
| Precondition | The request is not CLOSED. |
| Postcondition on success | RESOLVED: resolution time set, SLA status MET or BREACHED. CLOSED: closing time set. REOPENED: resolution time and note cleared, reopening count increased. One audit record exists for the change. |
| Postcondition on failure | Status, times, note and count are unchanged; no audit record and no notification. |
| Boundary conditions | The third reopening is accepted, the fourth rejected. A resolution exactly at the SLA deadline is MET. A note of spaces only counts as missing. |
| Side effects | An email for each recipient who turned it on (FR-110). |

**FS-2: Escalate priority** (FR-50 – FR-56)

| Field | Specification |
|---|---|
| Function | Raise the priority of unresolved requests that are late or endangered. |
| Inputs | None entered by the user; the system reads status, SLA status, priority and assigned technician |
| Source of inputs | Database; started by a manager (`POST /manager/reports/escalation/run`) |
| Outputs | Number of escalated requests |
| Destination | Reports page; database; audit log; notifications |
| Action | For each OPEN, IN_PROGRESS or REOPENED request, apply DT-3. If the priority changes: save it, notify the assigned technician and the requester, and write PRIORITY_ESCALATED with old priority, new priority and reason. |
| Requires | Stored SLA statuses from the scheduled refresh (FR-43) |
| Precondition | The user has the MANAGER role. |
| Postcondition | Every matching request is exactly one level higher than before the run. CRITICAL requests are unchanged. |
| Boundary conditions | At 74% of the SLA time a request is not escalated; at exactly 75% it is, if it has no technician; at 100% it is, with or without a technician. |
| Side effects | The SLA deadline does not change, but the SLA status is later calculated with the shorter duration of the new priority (section 9, item 15). Running the check again can therefore raise the same request again. |

### 4.17 Decision Tables

**DT-1: Who may change the status.** "–" means the condition does not matter. The first matching column applies.

| | R1 | R2 | R3 | R4 | R5 | R6 | R7 | R8 |
|---|---|---|---|---|---|---|---|---|
| Transition is valid (FR-21) | No | Yes | Yes | Yes | Yes | Yes | Yes | Yes |
| Target status | – | IN_PROGRESS | RESOLVED | RESOLVED | CLOSED | REOPENED | REOPENED | any |
| User is a MANAGER or the *responsible person* (*) | – | Yes | Yes | Yes | Yes | Yes | Yes | No |
| Resolution note exists | – | – | Yes | No | – | – | – | – |
| Already reopened 3 times | – | – | – | – | – | No | Yes | – |
| **Accept and save** | | X | X | | X | X | | |
| **Reject, no change** | X | | | X | | | X | X |

(*) For IN_PROGRESS and RESOLVED, the responsible person is the assigned technician; if nobody is assigned, only a MANAGER
qualifies. For CLOSED and REOPENED, it is the requester. A technician who opened a request can therefore close it as its
requester, but an assigned technician cannot close somebody else's request.

**DT-2: SLA status** (FR-42). *Used time* is the time since creation divided by the SLA duration of the current priority.

| | R1 | R2 | R3 | R4 | R5 |
|---|---|---|---|---|---|
| Request is RESOLVED or CLOSED | No | No | No | Yes | Yes |
| Used time | < 75% | ≥ 75% and < 100% | ≥ 100% | – | – |
| Resolved by the deadline (inclusive) | – | – | – | Yes | No |
| **SLA status** | ON_TRACK | AT_RISK | BREACHED | MET | BREACHED |

The used time of an unresolved request is calculated in whole minutes. REOPENED requests are first set to ON_TRACK; the next
refresh evaluates them again from the original creation time.

**DT-3: Escalation** (FR-50 – FR-56)

| | R1 | R2 | R3 | R4 | R5 | R6 |
|---|---|---|---|---|---|---|
| Request is unresolved | No | Yes | Yes | Yes | Yes | Yes |
| SLA status | – | ON_TRACK | AT_RISK | AT_RISK | BREACHED | BREACHED |
| Technician assigned | – | – | Yes | No | – | – |
| Priority is CRITICAL | – | – | – | No (**) | No | Yes |
| **Raise priority by one level** | | | | X | X | |
| **List as manager alert** | | | | | | X |
| **No action** | X | X | X | | | |

(**) An AT_RISK request without a technician that is already CRITICAL stays unchanged and is not yet an alert.

### 4.18 Requirement Attributes

All FR requirements are functional **system** requirements; the user requirements are in section 2.4 and the non-functional
requirements in section 6.

- **Source:** *T4* is Topic 4 of the course guide, *G* with a number is a section of the guide, *KAN* is a Jira card, *DEF* is a
  defect in section 8.6, and *commit* is the commit that introduced the behavior without a card. *(D)* marks a requirement
  derived from the domain (service level and flow management).
- **Priority:** M must, S should, C could.
- **Since:** SRS version in which the requirement first appeared.
- **Status:** *Implemented*, or *Partial* with the item in section 9.

The first draft of this SRS was extracted from existing code. Rationale, source, priority and dependencies were added on
28 December 2026 by reading the code, commits and Jira cards. They have not been reviewed by a client or role-player yet
(section 9, item 16).

| ID | Source | Priority | Depends on | Status | Since | Verification |
|---|---|---|---|---|---|---|
| FR-01 | T4; KAN-13 | M | – | Implemented | 0.1 | SecurityIntegrationTest; manual sign-in (deployment.md 16) |
| FR-02 | KAN-13 | M | FR-01 | Implemented | 0.1 | UserServiceTest |
| FR-03 | T4; KAN-13, KAN-37; DEF D-11 | M | FR-02 | Implemented | 0.1, changed in 1.2 | RegistrationRulesTest; ManagerRoleRegistrationTest |
| FR-08 | KAN-37 | M | FR-03 | Implemented | 1.2 | AdminAccountTest |
| FR-09 | KAN-37 | M | FR-05, FR-08 | Implemented | 1.2 | AdminAccountTest |
| FR-04 | KAN-13 | M | FR-01 | Implemented | 0.1 | SecurityIntegrationTest |
| FR-05 | T4; KAN-13 | M | FR-01 | Implemented | 0.1 | SecurityIntegrationTest |
| FR-06 | KAN-13 | S | FR-01 | Implemented | 0.1 | Playwright `flows.spec.ts` |
| FR-07 | DEF D-06 | M | FR-01, NFR-12 | Implemented | 1.0 | UiAccessibilityTest; Playwright `flows.spec.ts` |
| FR-10 | T4; KAN-10, KAN-11 | M | FR-01 | Implemented | 0.1 | ServiceRequestWorkflowIntegrationTest; BugFixIntegrationTest |
| FR-11 | T4; KAN-10 | M | FR-10 | Implemented | 0.1 | ServiceRequestServiceTest |
| FR-12 | T4; KAN-11, KAN-36; DEF D-12 | M | FR-04, FR-11 | Implemented | 0.1, changed in 1.2 | WorkflowRulesTest |
| FR-13 | T4; KAN-12, KAN-24 | M | FR-10, FR-30 | Partial (item 13) | 0.1 | DashboardPaginationTest; ServiceRequestRepositoryTest (filter query) |
| FR-14 | T4; KAN-10, KAN-34, KAN-35 | M | FR-30 | Implemented | 0.1, changed in 1.2 | WorkflowRulesTest; BugFixIntegrationTest |
| FR-15 | KAN-24 | S | FR-13 | Implemented | 1.0 | DashboardPaginationTest; Week6RegressionTest |
| FR-20 | T4; KAN-6 | M | – | Implemented | 0.1 | RequestStatusTest |
| FR-21 | T4; KAN-6 | M | FR-20 | Implemented | 0.1 | RequestStatusTest; StatusTransitionServiceTest |
| FR-22 | T4; KAN-6 | M | FR-21 | Implemented | 0.1 | StatusTransitionServiceTest |
| FR-23 | T4; KAN-6 | M | FR-21 | Implemented | 0.1 | StatusTransitionServiceTest; ServiceRequestWorkflowIntegrationTest |
| FR-24 | T4; KAN-15 | M | FR-21, FR-80 | Implemented | 0.1 | AuditLogIntegrationTest |
| FR-25 | T4; KAN-35; DEF D-10 | M | FR-21, FR-30 | Implemented | 1.2 | WorkflowRulesTest |
| FR-26 | T4; KAN-35; DEF D-10 | M | FR-21 | Implemented | 1.2 | WorkflowRulesTest |
| FR-27 | T4; KAN-34 | M | FR-14, FR-21 | Implemented | 1.2 | WorkflowRulesTest; ResolutionNotesRequiredTest |
| FR-28 | T4; KAN-33 | M | FR-21, FR-26 | Implemented | 1.2 | WorkflowRulesTest; ReopenLimitTest |
| FR-30 | T4; KAN-10 | M | FR-05 | Implemented | 0.1 | StatusTransitionServiceTest; ServiceRequestWorkflowIntegrationTest |
| FR-31 | KAN-15 | M | FR-30, FR-80 | Implemented | 0.1 | ServiceRequestWorkflowIntegrationTest |
| FR-40 | T4 (D); KAN-7 | M | FR-10 | Implemented | 0.1 | SlaServiceTest |
| FR-41 | T4 (D); KAN-7 | M | FR-40 | Implemented | 0.1 | SlaServiceTest |
| FR-42 | T4 (D); KAN-7 | M | FR-41 | Implemented; see item 15 | 0.1 | SlaServiceTest |
| FR-43 | KAN-21 | M | FR-42 | Implemented | 0.1 | NotificationIntegrationTest; ServiceRequestWorkflowIntegrationTest |
| FR-44 | T4 (D); KAN-38 | S | FR-10 | Implemented | 1.2 | WorkflowRulesTest |
| FR-45 | T4 (D); KAN-38 | S | FR-44, FR-100 | Implemented | 1.2 | WorkflowRulesTest |
| FR-50 | T4 change challenge (D); KAN-17 | M | FR-42, FR-30 | Implemented | 0.1 | EscalationServiceTest |
| FR-51 | T4 change challenge (D); KAN-17 | M | FR-42 | Implemented | 0.1 | EscalationServiceTest |
| FR-52 | T4 change challenge (D); KAN-17 | M | – | Implemented | 0.1 | EscalationServiceTest |
| FR-53 | KAN-17 | M | FR-20 | Implemented | 0.1 | EscalationServiceTest |
| FR-54 | KAN-17 | M | FR-80 | Implemented | 0.1 | EscalationServiceTest |
| FR-55 | KAN-17, KAN-18 | M | FR-05, FR-50, FR-51 | Implemented | 0.1 | ServiceRequestWorkflowIntegrationTest |
| FR-56 | KAN-17 | S | FR-52, FR-75 | Implemented | 1.0 | EscalationServiceTest |
| FR-60 | T4; KAN-12 | M | FR-20 | Implemented | 0.1, changed in 1.2 | Week6RegressionTest; UiAccessibilityTest; WorkflowRulesTest |
| FR-70 | T4 (D); KAN-16 | S | FR-21 | Implemented; see item 14 | 0.1 | ReportingServiceTest |
| FR-71 | T4 (D); KAN-16 | S | FR-21 | Implemented | 0.1 | ReportingServiceTest |
| FR-72 | KAN-16, KAN-18 | S | FR-10 | Implemented | 0.1 | ReportingServiceTest; ServiceRequestWorkflowIntegrationTest |
| FR-73 | KAN-16 | S | FR-42 | Implemented | 0.1 | ReportingServiceTest |
| FR-74 | KAN-16 | C | FR-30 | Implemented | 0.1 | ReportingServiceTest |
| FR-75 | T4; KAN-18 | S | FR-05, FR-70 – FR-74 | Implemented | 0.1 | ServiceRequestWorkflowIntegrationTest |
| FR-80 | T4; KAN-15 | M | – | Partial (item 12) | 0.1 | AuditLogServiceTest; WorkflowRulesTest |
| FR-81 | KAN-15 | M | FR-80 | Implemented | 0.1 | AuditLogServiceTest |
| FR-82 | KAN-18 | S | FR-05, FR-80 | Implemented | 0.1 | SecurityIntegrationTest |
| FR-90 | KAN-20 | M | FR-21 | Implemented | 0.2 | NotificationServiceTest |
| FR-91 | KAN-20 | M | FR-30 | Implemented | 0.2 | NotificationServiceTest; ServiceRequestWorkflowIntegrationTest |
| FR-92 | KAN-20, KAN-21 | S | FR-42 | Implemented | 0.2 | NotificationServiceTest |
| FR-93 | KAN-21 | S | FR-50, FR-51 | Implemented | 0.2 | NotificationServiceTest |
| FR-94 | KAN-20; DEF D-08 | M | FR-01 | Implemented | 0.2 | Week6RegressionTest; NotificationServiceTest |
| FR-95 | KAN-20 | S | FR-94 | Implemented | 0.2 | UiAccessibilityTest |
| FR-96 | KAN-20 | C | – | Partial (item 12) | 0.2 | NotificationServiceTest |
| FR-97 | KAN-21 | S | FR-43, FR-92 | Implemented | 0.3 | ServiceRequestWorkflowIntegrationTest; NotificationIntegrationTest |
| FR-100 | KAN-22, KAN-36 | S | FR-12 | Implemented | 0.2, changed in 1.2 | CommentServiceTest; WorkflowRulesTest |
| FR-101 | KAN-22 | S | FR-100 | Implemented | 0.2 | CommentServiceTest |
| FR-102 | KAN-22 | M | FR-101 | Implemented | 0.2 | CommentServiceTest; ServiceRequestWorkflowIntegrationTest |
| FR-103 | KAN-22 | S | FR-100 | Implemented | 0.2 | CommentServiceTest |
| FR-104 | KAN-22 | M | FR-100 | Implemented | 0.2 | CommentServiceTest; ServiceRequestWorkflowIntegrationTest |
| FR-105 | KAN-22 | S | FR-80, FR-100 | Implemented | 0.2 | CommentServiceTest |
| FR-110 | KAN-21 | C | FR-90 – FR-93 | Implemented | 0.3 | NotificationIntegrationTest |
| FR-111 | KAN-21 | C | FR-110 | Implemented | 0.3 | NotificationIntegrationTest |
| FR-112 | KAN-21 | C | FR-110 | Implemented | 0.3 | NotificationIntegrationTest |
| FR-113 | KAN-21 | C | FR-110 | Implemented | 0.3 | NotificationIntegrationTest |
| FR-114 | T4; KAN-21 | C | – | Implemented | 0.3 | Inspection of `application.properties` and `docker-compose.yml` |
| FR-115 | KAN-21 | C | FR-110 | Implemented | 0.3 | NotificationIntegrationTest |
| FR-120 | KAN-23 | S | FR-01 | Implemented | 0.3 | ProfileIntegrationTest |
| FR-121 | KAN-23 | S | FR-120 | Implemented | 0.3 | ProfileIntegrationTest; UserServiceTest |
| FR-122 | KAN-23 | S | FR-02 | Implemented | 0.3 | UserServiceTest; ProfileIntegrationTest |
| FR-123 | KAN-23 | C | FR-110 | Implemented | 0.3 | ProfileIntegrationTest |
| FR-124 | KAN-23 | M | FR-120 | Implemented | 0.3 | ProfileIntegrationTest |
| FR-130 | KAN-27 | C | – | Implemented | 0.4 | OpenApiDocsTest |
| FR-131 | KAN-27 | S | FR-130, FR-04 | Implemented | 0.4 | OpenApiDocsTest; OpenApiDisabledTest |
| FR-140 | G8; commit f490c46 | S | – | Implemented | 1.0 | MonitoringIntegrationTest |
| FR-141 | commit f490c46 | C | – | Implemented | 1.0 | MonitoringIntegrationTest |
| FR-142 | commit f490c46 | M | FR-140 | Implemented | 1.0 | Trial record (deployment.md 16) |
| FR-143 | G8; commit f490c46 | S | – | Implemented | 1.0 | MonitoringIntegrationTest |
| FR-144 | G8; commit f490c46 | S | FR-143 | Implemented | 1.0 | MonitoringIntegrationTest |
| FR-145 | commit f490c46 | S | FR-01 | Implemented | 1.0 | MonitoringIntegrationTest |
| FR-146 | commit f490c46 | C | FR-141 | Implemented | 1.0 | No automated test; dashboard trial (deployment.md 16) |

---

## 5. Data Model

### 5.1 Entities

```mermaid
erDiagram
    USERS ||--o{ SERVICE_REQUESTS : "opens (requester)"
    USERS |o--o{ SERVICE_REQUESTS : "is assigned (technician)"
    USERS |o--o{ AUDIT_LOGS : "performs"
    USERS ||--o{ NOTIFICATIONS : "receives"
    USERS ||--o{ COMMENTS : "writes"
    SERVICE_REQUESTS |o--o{ NOTIFICATIONS : "related request"
    SERVICE_REQUESTS ||--o{ COMMENTS : "has"
```

**User** (`users`): id, username (unique), password (BCrypt), fullName, role, notificationEmail (optional),
emailNotificationsEnabled (counts as on if empty).

**ServiceRequest** (`service_requests`): id, category, description (at most 255 characters), status, priority, slaStatus,
slaDeadline, resolutionNotes, createdAt, updatedAt, resolvedAt, closedAt, reopenCount, responseDeadline (optional), firstRespondedAt
(optional), requester (User), assignedTechnician (User).

**AuditLog** (`audit_logs`): id, action, entityType, entityId, oldValue, newValue, details, performedBy (User), performedAt.
It refers to a request by entityType and entityId, not by a foreign key.

**Notification** (`notifications`): id, type (NotificationType), title, message, read (boolean), readAt, createdAt,
recipient (User), relatedRequest (ServiceRequest).

**Comment** (`comments`): id, content (TEXT), internal (boolean), createdAt, updatedAt, author (User),
serviceRequest (ServiceRequest).

### 5.2 Relationships
- A User can open many ServiceRequests (requester).
- A technician can be assigned to many ServiceRequests (assignedTechnician).
- An AuditLog is produced by at most one User (performedBy).
- A User can receive many Notifications (recipient).
- A ServiceRequest can be related to many Notifications (relatedRequest).
- A User can write many Comments (author).
- A ServiceRequest can have many Comments.

### 5.3 Schema Management
The database schema is versioned with Flyway migrations (`src/main/resources/db/migration`): `V1__baseline_schema.sql`,
`V2__add_reopen_count.sql`, `V3__add_first_response.sql` and `V4__backfill_reopen_count.sql` (takes the count of existing
requests from the audit log). Hibernate does not change the schema; it only validates that the entities match it
(`ddl-auto=validate`). Demo users are loaded from a separate location, `db/seed/V1_1__seed_demo_users.sql`; in production this
is turned off with `FLYWAY_LOCATIONS=classpath:db/migration`. The tests build the schema with the same migrations.

---

## 6. Non-Functional Requirements

Each requirement has an observable measure and the condition under which it applies. All are system requirements.

| ID | Category | Requirement | Measure, threshold and conditions | Verification | Source | Priority | Status | Since |
|---|---|---|---|---|---|---|---|---|
| NFR-01 | Security | Passwords shall not be stored in plain text. | Every stored value is a BCrypt hash | UserServiceTest | T4; KAN-13 | M | Implemented | 0.1 |
| NFR-02 | Security | Roles without permission shall not reach protected pages. | An EMPLOYEE gets no content from any `/manager/**` page | SecurityIntegrationTest | T4; KAN-13 | M | Implemented | 0.1 |
| NFR-03 | Security | In production, the database password shall be supplied outside the code. | Startup fails if `POSTGRES_PASSWORD` is missing; `deploy.sh` rejects default values | Trial on 28 December (deployment.md 16) | G6 | M | Implemented | 0.1 |
| NFR-04 | Portability | The system shall start with one command. | `docker compose up --build` on a clean clone brings `app` and `db` to `healthy`; Docker Compose 2.24 or later | Trial on 28 December (deployment.md 16) | G8; KAN-9 | M | Implemented | 0.1 |
| NFR-05 | Testability | Tests shall run without an external database. | `mvn -B clean verify` passes on H2 with JaCoCo line coverage of at least 80% | CI; section 8.1 | G7; KAN-28 | M | Implemented | 0.1 |
| NFR-06 | Continuity | Build and tests shall run automatically. | On every push to `main` or `develop` and every PR to `main` | `ci.yml`; run history | G8; KAN-9 | M | Implemented | 0.1 |
| NFR-07 | Maintainability | Code shall be layered. | Separate controller, service, repository and model packages | Inspection | G4 | S | Implemented | 0.1 |
| NFR-08 | Auditability | Status changes shall be traceable. | 100% of status changes create one audit record with user, time, old and new value | AuditLogIntegrationTest | T4; KAN-15 | M | Implemented | 0.1 |
| NFR-09 | Usability | The interface shall be responsive. | No horizontal overflow on 11 pages at 1280, 412 and 390 px width | Playwright `pages.spec.ts` (25 December) | KAN-12 | S | Implemented | 0.1 |
| NFR-10 | Privacy | Email shall not carry sensitive request details. | Body contains only event type and request number; SMTP credentials only in environment variables | NotificationIntegrationTest | KAN-21 | M | Implemented | 0.3 |
| NFR-11 | Maintainability | The schema shall change only through versioned Flyway migrations. | `ddl-auto=validate`; startup fails on a mismatch | Every test run | commit daa5f2d | S | Implemented | 0.3 |
| NFR-12 | Security | POST requests shall require a CSRF token. | 403 for every POST without a token | SecurityIntegrationTest | KAN-25 | M | Implemented | 1.0 |
| NFR-13 | Security | User input shall not run as script. | Templates escape output; script tags, quoted event handlers and `javascript:` are removed from parameters | XssFilterTest | KAN-25 | M | Implemented | 1.0 |
| NFR-14 | Security | Responses shall carry security headers. | `X-Content-Type-Options`, `X-Frame-Options`, `X-XSS-Protection` on every page; HSTS over HTTPS | SecurityIntegrationTest | KAN-25 | S | Implemented | 1.0 |
| NFR-15 | Security | The request rate per client shall be limited. | At most 100 requests per minute per IP address; above that, 429 | RateLimitFilterTest (below the limit only) | KAN-25 | S | Partial (item 10) | 1.0 |
| NFR-16 | Security | Parallel sessions shall be limited. | At most 3 sessions per user | Inspection of `SecurityConfig`; no automated test | KAN-25 | C | Implemented | 1.0 |
| NFR-17 | Security | Code, dependencies, image and git history shall be scanned. | On every push to `main` and once a week | `security.yml`; section 8.5 | commit ad38aa4 | S | Implemented | 1.0 |
| NFR-18 | Performance | Paginated queries shall be fast. | p95 below 500 ms and at most 4 SQL statements per query; 1,000 requests, 20 per page, 5 warm-ups and 30 sequential measurements on H2 | ServiceRequestPerformanceTest; section 8.4 | KAN-24, KAN-26 | S | Implemented | 1.0 |
| NFR-19 | Accessibility | The interface shall follow WCAG 2.1 AA. | 0 axe-core 4.14 violations on 11 pages in 5 browser profiles | Playwright (25 December); UiAccessibilityTest | commit 6b90b44 | S | Implemented | 1.0 |
| NFR-20 | Compatibility | The interface shall work in the main browser engines. | All Playwright flows pass in Chromium, Firefox and WebKit, desktop and mobile | Playwright (25 December) | commit 6b90b44 | S | Implemented | 1.0 |
| NFR-21 | Observability | Health and metrics shall be readable from outside the application. | Readiness and Prometheus endpoints respond on port 8081 | MonitoringIntegrationTest | G8; commit f490c46 | S | Implemented | 1.0 |

---

## 7. System Architecture

### 7.1 Layered Architecture

```mermaid
graph TB
    B["Web browser"]

    subgraph APP["Spring Boot application"]
        subgraph FIL["Request chain"]
            F1["RequestIdListener<br/>AccessLogFilter"] --> F2["Spring Security<br/>session, role, CSRF"] --> F3["XssFilter"] --> F4["RateLimitFilter"]
        end
        subgraph WEB["Presentation: Controller + Thymeleaf"]
            C1["AuthController<br/>ProfileController"]
            C2["DashboardController<br/>ServiceRequestController"]
            C3["NotificationController"]
            C4["ReportController<br/>UserController"]
        end
        subgraph SVC["Business logic: Service"]
            S1["UserService"]
            S2["ServiceRequestService<br/>StatusTransitionService<br/>SlaService"]
            S3["CommentService<br/>NotificationService"]
            S4["ReportingService<br/>EscalationService"]
            S5["AuditLogService"]
        end
        SCH["SlaNotificationScheduler"]
        ML["NotificationEmailService"]
        REPO["Data access: Spring Data JPA repositories"]
        ACT["Actuator :8081<br/>HelpdeskMetrics"]
    end

    DB[("PostgreSQL 16<br/>H2 in tests")]
    SMTP["SMTP server<br/>(optional)"]

    B -->|HTTP :8080| FIL
    FIL --> WEB
    WEB --> SVC
    SCH -->|every 60 s| S2
    S3 -.->|event after commit| ML
    ML --> SMTP
    SVC --> REPO
    ACT --> REPO
    REPO --> DB
```

| Layer | Responsibility |
|---|---|
| Presentation | Takes form data, calls the services, produces HTML. |
| Business logic | State machine, SLA, escalation, notification, reporting and audit rules. The transaction boundary is here. |
| Data access | JPA repositories; pagination and filter queries. |
| Schema | Flyway migrations; Hibernate only validates. |

### 7.2 Architecture Decisions

| Decision | Alternative | Why | Cost |
|---|---|---|---|
| **Flyway manages the schema** (`daa5f2d`) | `ddl-auto=update`, the earlier setting | Changes are versioned and reviewable, and the tests run the same migrations. The earlier `data.sql` never ran on PostgreSQL. | Every entity change needs a migration that runs on both PostgreSQL and H2. Migrations are not reversed automatically; a rollback may need a backup. |
| **Email is sent after commit through an event** (`5da89c5`) | Sending inside the business transaction | A rollback sends no email, and an SMTP error cannot undo a request change. | A failed email is only logged and not retried. |
| **HTML is rendered on the server with Thymeleaf** | A JSON API with a separate browser application | One build, one deployment and one permission check for a small team; form tests run with MockMvc. | Other programs cannot use the system through an API; every action reloads the page. |

For the third decision, no discussion was recorded at the time. The reasoning was written down later from the code.

### 7.3 Example Flow: Status Change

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
    C->>S: changeStatus(...)
    S->>V: check transition and permission
    alt Transition invalid, user not responsible, or note missing
        S-->>C: error, nothing is saved
        C-->>K: 302 /requests/{id} with error message
    else Accepted
        S->>L: evaluateSlaStatus(request, now)
        L-->>S: MET or BREACHED
        S->>A: log(STATUS_CHANGED)
        S->>N: notifyStatusChange(...)
        S-->>C: updated request
        N-->>E: email event after commit (if email is on)
        C-->>K: 302 /requests/{id} with success message
    end
```

### 7.4 Deployment Architecture

```mermaid
graph LR
    U["Browser"] -->|:8080| APP
    subgraph HOST["Docker host (Docker Compose)"]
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
- The production settings (`docker-compose.prod.yml`) close the database port and Swagger UI, do not load the demo users, and require a database password.
- Installation steps are in [deployment.md](deployment.md).

### 7.5 CI/CD

| Workflow | Trigger | Steps |
|---|---|---|
| CI Pipeline | Push to `main` / `develop`, PR to `main` | Build, tests, JaCoCo report, Docker image check |
| Security Scan | The same, and every Monday at 06:00 (Türkiye time) | Gitleaks (leaked secrets), CodeQL (code), Trivy (Dockerfile, image, dependencies) |

---

## 8. Test Report and Defect Log

### 8.1 Summary

| Revision | Maven tests | Line coverage | Branch coverage | Source |
|---|---|---|---|---|
| `0e5869a` (25 December) | 173 passed, 0 failed, 0 skipped | 93.7% (990 / 1,057) | 81.8% (239 / 292) | [CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/51800433649); coverage from a separate run on 28 December |
| `eba8bbb` (28 December) | 187 passed, 0 failed, 0 skipped | 93.44% (1,025 / 1,097) | 81.13% (245 / 302) | [Week 6 regression report](week6-regression-report.md); [CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52299038844) |
| `cf15c6e` (29 December, `main`) | Not run: the tests do not compile (D-14) | – | – | [CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52488862885) |
| `003d3ce` (29 December, [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10)) | 240 passed, 0 failed | 95.5% | Not stated | Local run reported with the PR, not a CI run |

| Criterion | Result | Target |
|---|---|---|
| Line coverage (JaCoCo) | Met in every revision above in which the tests ran | 80% |
| Browser tests (Playwright) | **78 passed**, 0 failed, 2 skipped (25 December) | All pass |
| axe-core accessibility violations | **0** (25 December) | 0 |

The Playwright and axe results are taken from the [Week 5 report](week5-ui-accessibility-report.md) and were not run again
for this version. The Playwright tests do not run in CI. The figures in 8.2 – 8.5 belong to revision `0e5869a`.

### 8.2 Test Distribution (`0e5869a`)

| Area | Test classes | Tests |
|---|---|---:|
| State machine | RequestStatusTest, StatusTransitionServiceTest | 21 |
| Request management | ServiceRequestServiceTest, ServiceRequestWorkflowIntegrationTest, DashboardPaginationTest | 22 |
| SLA and escalation | SlaServiceTest, EscalationServiceTest | 25 |
| Reporting | ReportingServiceTest | 13 |
| Audit log | AuditLogServiceTest, AuditLogIntegrationTest | 5 |
| Notifications and email | NotificationServiceTest, NotificationIntegrationTest | 16 |
| Comments and internal notes | CommentServiceTest | 13 |
| User, registration, profile | UserServiceTest, AuthControllerTest, ProfileIntegrationTest | 18 |
| Security | SecurityIntegrationTest, XssFilterTest, RateLimitFilterTest | 15 |
| Interface accessibility | UiAccessibilityTest | 8 |
| API documentation | OpenApiDocsTest, OpenApiDisabledTest | 6 |
| Monitoring and logging | MonitoringIntegrationTest | 7 |
| Data access and performance | ServiceRequestRepositoryTest, ServiceRequestPerformanceTest | 4 |
| **Total** | **25 classes** | **173** |

### 8.3 Coverage by Package (`0e5869a`)

| Package | Line coverage |
|---|---:|
| `controller` | 95.3% |
| `model` | 94.3% |
| `service` | 93.6% |
| `config` | 92.7% |
| `monitoring` | 92.6% |
| `exception` | 100% |

### 8.4 Performance (`0e5869a`)

On H2 data with 1,000 requests, 30 measurements after 5 warm-up queries:

| Query | p95 | Limit | Maximum SQL |
|---|---:|---:|---:|
| List filtered by status and priority | 3.7 ms | 500 ms | 4 |
| Request list of a technician | 10.8 ms | 500 ms | 4 |

These values measure only the query, one at a time, on an in-memory database. They are not a PostgreSQL test or a load test
with concurrent users.

### 8.5 Security Scans (28 December 2026)

| Tool | Result |
|---|---|
| Gitleaks | 43 commits scanned, no leak |
| CodeQL | Scan completed; the findings are in the Security tab on GitHub and were not evaluated in this report |
| Trivy (Dockerfile) | No HIGH / CRITICAL finding |
| Trivy (image) | **21 CRITICAL findings**, all in the application's Java dependencies (Tomcat, Spring, Thymeleaf, PostgreSQL driver). They are reported but do not stop the job (section 9, item 11) |

### 8.6 Defect Log

The log contains the significant defects that the commits, CI runs and reports show. Severity, class and prevention were assigned
on 28 December 2026 from that evidence, not at the time of each defect.

**Severity:** *Critical*: a security or data rule does not hold. *High*: a main function or the whole pipeline does not work.
*Medium*: a function is wrong but there is another way. *Low*: cosmetic.

| ID | Symptom | Found by | Affects | Class | Severity | Fixed by |
|---|---|---|---|---|---|---|
| D-01 | 2 of 69 tests failed in CI on 9 December with `UnsupportedOperationException` | CI | FR-70, FR-73 | Logic | High | `970dce0`, 10 December |
| D-02 | `docker compose up --build` failed on a clean clone | Running the build | NFR-04 | Configuration | High | `65509c6`, 11 December |
| D-03 | CI red for 3 runs on 14 December: the test application context did not load | CI | NFR-05, NFR-06 | Integration (test setup) | High | `19034b5`, 16 December |
| D-04 | CI red for 4 runs on 23 December: 5 tests failed with `NoSuchElementException` | CI | NFR-05, NFR-06 | Integration (test data) | High | `2e1415d`, 24 December |
| D-05 | The reports page gave a template error as soon as a request existed | New integration test | FR-72, FR-75 | Logic (template) | High | `82856ff`, 24 December |
| D-06 | Logout led to a 404 page and the session stayed open | Interface inspection, curl | FR-07 | Integration | Critical | `e676bbd`, 25 December |
| D-07 | Unknown addresses redirected to the dashboard (302) instead of 404; CI red | CI | FR-131 | Logic | Medium | `fd59d4b`, 28 December |
| D-08 | A user could mark as read or delete another user's notification | SRS inspection | FR-94 | Authorization | Critical | `eba8bbb`, 28 December |
| D-09 | A reopened request disappeared from both boards | SRS inspection | FR-60 | Requirement omission | High | `eba8bbb`, 28 December |
| D-10 | Any technician could process any request; any employee could close or reopen another person's request | SRS inspection, audit trial | FR-25, FR-26 | Authorization | Critical | `a25fb45` in [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10), 28 December |
| D-11 | Anyone could register as MANAGER, even with a one-character password | SRS inspection, audit trial | FR-03 | Authorization | Critical | MANAGER: `99f703e`, 29 December; every other role and the password check: `5890bf7` in [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10) |
| D-12 | Any signed-in user could read another employee's request | SRS inspection, audit trial | FR-12 | Authorization | Critical | `6f49109` in [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10), 28 December |
| D-13 | A request could be resolved without a note and reopened without limit | Audit against Topic 4 | FR-27, FR-28 | Requirement omission | High | `99f703e`, 29 December; also `bd0f43b`, `03d8f1f` in [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10) |
| D-14 | CI red on `main` for 2 pushes on 29 December: the tests did not compile | CI | NFR-05, NFR-06 | Integration (test setup) | High | `003d3ce` in [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10) |

**Analysis**

| ID | Root cause | Correction and regression evidence | Preventive step |
|---|---|---|---|
| D-01 | The metrics added closed requests to the list returned by the repository. The test repositories return immutable lists. | A separate list is built. ReportingServiceTest passes; CI is green from [10 December](https://github.com/mehmetusta03/it-helpdesk/actions/runs/48498765604). Failing run: [9 December](https://github.com/mehmetusta03/it-helpdesk/actions/runs/48301284146). | Done: one shared method combines the results for all three metrics. Rule: do not modify a collection received from another layer. |
| D-02 | The `Dockerfile` copied `mvnw` and `.mvn`, which are not in the repository. | The build stage uses the Maven image. The build was repeated successfully on Windows. | Done: since `988c962` (17 December) CI builds the Docker image on every push and PR. |
| D-03 | `ServiceRequestService` got a new dependency, NotificationService, but the `@Import` list of AuditLogIntegrationTest was not updated. | The import was added; AuditLogIntegrationTest passes. Failing run: [14 December](https://github.com/mehmetusta03/it-helpdesk/actions/runs/49288810753). | Proposed: run `mvn -B clean verify` before every push, and require green CI before merging to `main`. |
| D-04 | The new filter tests signed in as `testuser`, who did not exist in the test database, and the controller requires a stored user. | Both test classes create the user first. Failing run: [23 December](https://github.com/mehmetusta03/it-helpdesk/actions/runs/51346216328); first green run: [24 December](https://github.com/mehmetusta03/it-helpdesk/actions/runs/51586087958). | Same as D-03. Each test class creates its own users. |
| D-05 | The expression for the chart width could not be evaluated. No earlier test rendered the page with data. | The expression was rewritten. ServiceRequestWorkflowIntegrationTest renders the page with data. | Done: page tests use real services and stored data, not only an empty model. |
| D-06 | The menu used a GET link, but with CSRF protection Spring Security accepts logout only by POST. | Logout is a POST form in the shared menu. `UiAccessibilityTest.logoutWorksThroughPostForm` and the Playwright logout flow. | Done: one shared menu for all pages, and an automated logout test. |
| D-07 | The new handler for all exceptions (`e4c1fdf`) also caught "page not found". | A separate handler returns 404. OpenApiDisabledTest and `Week6RegressionTest.authenticatedUnknownRouteReturns404`. Failing run: [28 December](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52293518980). | Done: a regression test for unknown addresses. The change was pushed directly to `main`; see D-03. |
| D-08 | The notification was looked up only by its ID, without the signed-in user. | The lookup uses ID and recipient. Two tests in Week6RegressionTest failed before the fix and pass after it. | Done: tests for a foreign user and a foreign manager. Rule: every operation on a personal record checks its owner. |
| D-09 | REOPENED was added to the lifecycle, but the boards had columns for four statuses only, and no requirement named the fifth. | A fifth column in both boards. Week6RegressionTest failed before the fix and passes after it. | Done: FR-60 now requires a column for every status. |
| D-10 | The rule checked only the role of the user, not their relation to the request. FR-23 described only what an employee may not do. | FR-25, FR-26 and DT-1. In WorkflowRulesTest, 6 of 11 tests failed before the fix (`90859cd`) and all pass after it. | Done: a decision table covers role and relation, and tests follow its columns. |
| D-11 | The form and the server accepted the role as an input. The password length was checked only in the browser. | FR-03, FR-08, FR-09. RegistrationRulesTest: 4 of 4 tests failed before the fix (`72b54b0`) and pass after it. AdminAccountTest covers FR-08 and FR-09. | Rule: permission and validation rules are checked on the server; the browser check is only a help for the user. |
| D-12 | The detail page required only a signed-in user. | FR-12, FR-60, FR-100. In WorkflowRulesTest, 3 of 15 tests failed before the fix (`055fdb1`) and all pass after it. | Same rule as D-08. |
| D-13 | The first SRS was extracted from the existing code, so rules missing in the code were also missing in the SRS. | FR-27, FR-28. In WorkflowRulesTest, 4 of 19 tests failed before the note rule (`095fabf`) and 2 of 21 before the limit (`2a7b8a6`); all pass after them. | Done: requirements now record their source, so they can be compared with the course topic (section 4.18). |
| D-14 | Two test classes import `MockBean` from a package that does not exist in Spring Boot 3.2.1. | The import was corrected. All 240 tests pass in a local run. Failing run: [29 December](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52488862885). | Same as D-03. |

The failure counts of D-10 – D-13 are taken from the TDD table in [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10); these commits have no CI run of their own.

**Patterns.** Four of the 14 defects (D-08, D-10, D-11, D-12) are authorization defects with the same cause: the code checked that a
user was signed in, or their role, but not their relation to the record. Five defects (D-01, D-03, D-04, D-07, D-14) reached `main` and
turned CI red because they were pushed before the full test suite had run successfully.

### 8.7 Not Covered

- No load or concurrency test was made.
- `RateLimitFilterTest` does not test the case above the limit (429).
- The automated tests use H2; PostgreSQL was checked only in the Playwright tests and in manual trials.
- Sending email to a real SMTP server was not tried.

### 8.8 Traceability

| Requirements | Implemented in | Verified by |
|---|---|---|
| FR-01 – FR-09 | SecurityConfig, AuthController, UserController, UserService, AdminAccountInitializer | SecurityIntegrationTest, AuthControllerTest, UserServiceTest, RegistrationRulesTest, AdminAccountTest, Playwright (logout) |
| FR-10 – FR-15 | ServiceRequestController, DashboardController, ServiceRequestService | ServiceRequestServiceTest, ServiceRequestWorkflowIntegrationTest, DashboardPaginationTest, WorkflowRulesTest |
| FR-20 – FR-28 | RequestStatus, StatusTransitionService, ServiceRequestService | RequestStatusTest, StatusTransitionServiceTest, WorkflowRulesTest |
| FR-30, FR-31 | ServiceRequestService | StatusTransitionServiceTest, ServiceRequestWorkflowIntegrationTest |
| FR-40 – FR-45 | SlaService, SlaNotificationScheduler, ServiceRequestService | SlaServiceTest, NotificationIntegrationTest, WorkflowRulesTest |
| FR-50 – FR-56 | EscalationService | EscalationServiceTest |
| FR-60 | ServiceRequestService, DashboardController, `kanban.html` | UiAccessibilityTest, Playwright, Week6RegressionTest, WorkflowRulesTest |
| FR-70 – FR-75 | ReportingService, ReportController | ReportingServiceTest, ServiceRequestWorkflowIntegrationTest |
| FR-80 – FR-82 | AuditLogService | AuditLogServiceTest, AuditLogIntegrationTest |
| FR-90 – FR-97 | NotificationService, NotificationController | NotificationServiceTest, NotificationIntegrationTest, Week6RegressionTest |
| FR-100 – FR-105 | CommentService | CommentServiceTest, WorkflowRulesTest |
| FR-110 – FR-115 | NotificationEmailService | NotificationIntegrationTest |
| FR-120 – FR-124 | ProfileController, UserService | ProfileIntegrationTest, UserServiceTest |
| FR-130, FR-131 | OpenApiConfig | OpenApiDocsTest, OpenApiDisabledTest |
| FR-140 – FR-145 | `monitoring` package | MonitoringIntegrationTest |
| FR-146 | `monitoring/` configuration | No automated test |

---

## 9. Known Limitations and Open Points

Statuses assume that [PR 10](https://github.com/mehmetusta03/it-helpdesk/pull/10) is merged. Item numbers are the same as in earlier versions. Items 10 and 15 were confirmed on 28 December with temporary tests on the
running application; items 11 – 14 are based on inspection of the code and scan results.

**Suggested order:** items 10 and 11 should be closed before real use.

| # | Topic | Status | Description |
|---:|---|---|---|
| 1 | Permission for status and resolution note | Resolved | Status changes and resolution notes now depend on the relation to the request (FR-14, FR-25, FR-26; defect D-10). |
| 2 | Schema management | Resolved | Flyway was added (section 5.3). |
| 3 | Escalation trigger | Partly resolved | The SLA refresh runs as a scheduled task. Priority escalation runs only when a manager starts it. |
| 4 | Test coverage | Resolved | The 80% target is exceeded (section 8.1). |
| 5 | Role selection at registration | Resolved | Every new account is an EMPLOYEE; the password length is checked on the server (FR-03; defect D-11). |
| 6 | Access to request details | Resolved | An employee can open only their own requests (FR-12; defect D-12). |
| 7 | Initial data | Resolved | Demo users are loaded by the Flyway seed migration. |
| 8 | Notification ownership | Resolved | Reading and deleting look up the notification by ID and signed-in recipient (defect D-08). |
| 9 | REOPENED requests missing from boards | Resolved | Both boards have a column for reopened requests (defect D-09). |
| 10 | Rate limit | **Open** (KAN-49) | `RateLimitFilter` runs after Spring Security, so it does not count `POST /login` attempts and does not slow down password guessing. The limit can also be bypassed by changing the `X-Forwarded-For` header. |
| 11 | Outdated dependencies | **Open** (KAN-48) | The libraries that come with Spring Boot 3.2.1 have known CRITICAL vulnerabilities (section 8.5). The version should be raised. |
| 12 | Unused record types | **Partly open** | Adding a resolution note is now recorded (RESOLUTION_ADDED). An SLA breach is not written to the audit log (SLA_BREACHED), and a new request creates no notification (REQUEST_CREATED). |
| 13 | Filtering and caching | **Open** (KAN-39 for caching) | The filter query exists but is not connected to the interface. The caching planned in KAN-24 was not implemented. |
| 14 | Definition of cycle time | **Open** | The code measures cycle time from creation, not from the start of work. This differs from the common Kanban definition and includes the waiting time. |
| 15 | SLA after escalation | **Open** | When the priority rises, the SLA deadline does not change, but the SLA status is calculated with the shorter duration of the new priority. Example: a LOW request opened 55 hours ago becomes BREACHED after it is raised to MEDIUM, although its deadline has not passed. |
| 16 | Client validation | **Open** | [customer-feedback.md](customer-feedback.md) lists comments from demos but gives no exact dates or names, and it is not a review of this document. No client or role-player has reviewed the requirements. The reopening limit, the first response times and the priorities in section 4.18 need confirmation. |
| 17 | Simultaneous changes | **Open** | Requests have no version check. If two users change the same request at the same moment, the last save wins. |
| 18 | Audit of role changes | **Open** | A role change (FR-09) is written only to the application log, without the manager who made it. The audit log page does not show it. |

### 9.1 Risks

Risks to the use of the product. Owners follow the responsibilities in the contributor files and are proposals until the team
confirms them.

| Risk | Likelihood | Impact | Mitigation | Proposed owner |
|---|---|---|---|---|
| A known vulnerability in a dependency is exploited (item 11) | Medium | High | Raise the Spring Boot version; read the weekly Trivy result | Ruhi Ensar Baştopçu |
| Passwords are guessed at the login page (item 10) | Medium | High | Count sign-in attempts; accept `X-Forwarded-For` only from the proxy | Mehmet Usta |
| Requirements do not match the client's needs (item 16) | Medium | High | Hold a recorded review with a role-player before delivery | Whole team |
| A migration makes the previous version unusable after a failed deployment | Low | High | Backup before every update; restore steps in [deployment.md](deployment.md), section 13 | Ruhi Ensar Baştopçu |
| Wrong SLA status after escalation leads to a second, unjustified escalation (item 15) | High | Medium | Decide whether the deadline should change with the priority, then align FR-41 and FR-42 | Utku Yüksel |

---

## 10. Revision History

Requirement changes with requester, reason, impact and decision are recorded in the change log of the process documents
(`docs/process/change-log.md`).

| Version | Date | Description |
|---|---|---|
| 0.1 | 11 December 2026 | First draft (Week 3), extracted from the existing code |
| 0.2 | 16 December 2026 | Week 4 features added: notification system, comment/note system, Notification and Comment entities |
| 0.3 | 17 December 2026 | Email notifications (FR-110–115) and user profile (FR-120–124, KAN-23) added; scheduled SLA refresh (FR-43, FR-97); email fields of the User entity and Flyway schema management (4.3); NFR-10, NFR-11; open points updated from the code (2 and 7 resolved, 3 partly, 8 new) |
| 0.4 | 22 December 2026 | API documentation (FR-130, FR-131, KAN-27) added |
| 1.0 | 28 December 2026 | Final version (KAN-32): use case model (section 3), architecture diagrams (section 7) and test report (section 8) added; Week 5 results included (FR-07, FR-15, FR-56, FR-140–146, NFR-12–21); requirements compared with the code and partly met ones marked **Partial**; old sections 3-8 renumbered as 4-10; open points updated (4 resolved, 9-15 new) |
| 1.1 | 28 December 2026 | Week 6 regression update: resolved issues 8 and 9, updated requirement traceability and linked actual test evidence. |
| 1.1 | 29 December 2026 | English translation by Mehmet Usta; resolution note, limit of 3 reopenings and blocked MANAGER registration added (`99f703e`). |
| 1.2 | 29 December 2026 | Version 1.1 extended (KAN-40). Client, stakeholders, scope limits and user requirements added (2.1, 2.4); rationale and attributes for every requirement (4.18); measures for every NFR; two form-based specifications (4.16) and three decision tables (4.17); architecture decisions (7.2); defect log with severity, class, root cause and prevention (8.6); risks (9.1). New rules FR-08, FR-09, FR-25 – FR-28, FR-44, FR-45; FR-03, FR-12, FR-14, FR-60 and FR-100 changed; items 1, 5 and 6 resolved, 12 partly, 16 – 18 new. |
