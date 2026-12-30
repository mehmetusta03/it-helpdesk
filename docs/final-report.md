# IT Help Desk and Service Request Workflow: Final Report

| | |
|---|---|
| **Course** | Software Engineering, Fall 2026, Manisa Celal Bayar University, Computer Engineering |
| **Team** | Group 4 / Team 37 |
| **Topic and method** | Topic 4, IT Help Desk; Kanban |
| **Release** | [v1.0.1](https://github.com/mehmetusta03/it-helpdesk/releases/tag/v1.0.1); the release page shows the source revision |
| **Repository** | [github.com/mehmetusta03/it-helpdesk](https://github.com/mehmetusta03/it-helpdesk) |
| **Board** | [mehmetustasb.atlassian.net](https://mehmetustasb.atlassian.net), project KAN |

| Member | Student ID | Role | GitHub |
|---|---|---|---|
| Mehmet Usta | 220315026 | Project leader, full-stack developer | mehmetusta03 |
| Burakhan Gültoplar | 220315020 | Frontend developer, UI/UX | Burakhan7 |
| Utku Yüksel | 220315027 | Backend developer, test engineer | YUKSELutku |
| Ruhi Ensar Baştopçu | 220315055 | DevOps and documentation engineer | Ensar514 |

## 1. Summary

The team built a web application in which employees open IT requests, technicians solve them and managers control deadlines, priorities and roles.
All 278 automated tests pass, line coverage is 95.1%, and every pull request is tested against the real Docker setup before it can be merged.

The product is stronger than the process behind it. Until 29 December the team worked without code reviews, without limits on the board and without a client session, and `main` was red several times.
On 30 December these gaps were closed as far as possible. The evidence for the improved process therefore covers only one day, and this report says so where it matters.

## 2. Product Scope

**Problem:** requests that arrive by phone or email have no visible status, get lost and miss their deadlines.

| Capability | What it does |
|---|---|
| Requests | Create a request with a category, a priority and a description |
| Workflow | Open, in progress, resolved, closed or reopened, each step only for the people involved |
| Deadlines | 4, 8, 24 or 72 hours by priority, with warnings and a record of missed deadlines |
| Priority | Escalation started by a manager, and manual changes with a decision about the deadline |
| Overview | Kanban board, reports and audit log |
| Communication | Comments, internal notes, notifications and optional email |

**Client:** the course topic names a university IT unit. A school friend of Mehmet, who is not in the team, played this role on 30 December ([customer-feedback.md](customer-feedback.md)).

**Out of scope:** several organizations, a public API, automatic diagnosis and a real production launch. The full requirements are in the [SRS](SRS.md).

## 3. Important Decisions

| Decision | Reason | Price |
|---|---|---|
| Server-side pages with Thymeleaf instead of a separate frontend | One application, one login, less code for four people | Every action reloads the page |
| Rules in the service layer (`StatusTransitionService`), used by pages and actions | The page offers exactly what the server allows | The class knows users and requests |
| Database changes only with Flyway | Every change is reviewed, repeatable and tested with existing data in CI | Going back to an older version needs the backup |
| The manager decides about the deadline when the priority changes | No automatic rule was fair in every case (section 4) | One more choice for the manager |
| Version number on each request | A form from an outdated page cannot overwrite newer work | The user has to reload the page |
| Email only after the database transaction, and off by default | A failed mail server never undoes the work of a user | Failed emails are not sent again |

The diagrams are in the appendix. They follow the code of this release.

## 4. Requirements and Changes

The SRS has 6 user requirements, 79 functional and 21 non-functional requirements. They come from the course topic, the analysis of the team, a comparison of the product with the topic on 28 December, and the client session.
Earlier versions of the SRS described interviews. There was no record of them, so the text was removed.

**Changes to rules that were already implemented** (all changes: [requirement-change-log.md](requirement-change-log.md)):

| Change | Before | After | Why |
|---|---|---|---|
| CR-04 | Any technician could work on any request, any user could open it | Only the people involved | Gap audit |
| CR-05 | People chose their role when registering | Everyone starts as an employee, managers give roles | Gap audit |
| CR-07 | A new priority changed the SLA status but not the deadline | The manager keeps or restarts the deadline | Discussion in the team |
| CR-10 | The last save won | A change from an outdated page is rejected | TDD cycle of Utku |
| CR-12 | Nobody could reopen a request after three times | A manager can | **Client** |

**Change challenge (CR-01):** priority-based escalation. A manager starts a check that raises the priority of late requests, and of requests at risk without a technician, by one level.

**One requirement from start to end (CR-12):**

| Step | Evidence |
|---|---|
| Source | Client session, question 3: "What if the problem is still not solved after the fourth time?" (translated) |
| Requirement | FR-21: the requester can reopen three times, after that only a manager |
| Failing tests | `7191b5e`: 251 tests, 4 failures |
| Code | `7cf7ecd`: 251 tests passed |
| Review | Pull request 24, tested and approved by Burakhan |
| Acceptance | The client accepted the new rule on the same day |

## 5. Testing

### 5.1 Results

| Check | Result |
|---|---|
| Automated Java tests | 278, all passed |
| Line coverage | 95.1% (target 80%) |
| Branch coverage | 85.8% |
| Browser tests in Chromium, Firefox and mobile Chrome | 50 passed, 4 skipped |
| Accessibility (axe-core, WCAG 2.1 AA) | No violations in the tested pages |
| Request lifecycle on Docker with PostgreSQL | Passed, also after an update with existing data |
| Speed with 1,000 requests in the database | 95% of the queries took less than 11 ms (limit 500 ms); H2, 28 December |

Source: [CI run 52813301450](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52813301450) and [SRS, section 8](SRS.md).

### 5.2 Test-Driven Development

Each member has an own cycle with a failing test in one commit and the code in the next. Outputs and decisions are in [tdd-cycles.md](tdd-cycles.md).

| Member | Rule | Red | Failures | Green |
|---|---|---|---:|---|
| Mehmet | Priority change and deadline | `36ab997` | 10 | `562fd56` |
| Burakhan | Role changes in the audit log | `95f9007` | 2 | `23b4ac0` |
| Utku | No changes from an outdated page | `5645784` | 4 | `32d3075` |
| Ensar | A missed deadline is recorded once | `8712048` | 9 | `7fd61c1` |
| Mehmet | Limit for sign-in attempts | `5d6fe41` | 5 | `3d037a6` |

**What to know about them:** AI tools wrote the tests and the code. The members discussed and approved the rules and scenarios. The first five cycles of 29 December share two commits and did not compile at first, so they do not count.
Most of the older code was not written test-first.

![A change from an outdated page is rejected](images/evidence/stale-page-rejected.png)

*Mehmet's review test of Utku's cycle: the manager had changed the priority in another window.*

![A missed deadline in the audit log](images/evidence/sla-breach-audit.png)

*Mehmet's review test of Ensar's cycle: one entry for the missed deadline, written by the system. Both pictures were taken before the interface got Turkish names for all values.*

### 5.3 Would the Tests Find a Mistake?

The time for critical requests was changed from 4 to 8 hours on purpose. Three of 267 tests failed and CI blocked the merge. After the change back, all tests passed ([fault-injection.md](fault-injection.md)).

## 6. Integration, Delivery and Operation

**Pipeline:** every pull request runs the build and all tests, builds the Docker image, starts the application with a filled database from the previous version, and runs the request lifecycle and the browser tests.
A second workflow looks for secrets, unsafe code and vulnerable libraries.

**Failures:** 18 of 55 CI runs on `main` failed until 29 December. `main` was red six times, for 10 minutes to 46 hours. Since the branch is protected, no run on `main` has failed.
The most useful failure was the last one: five pull requests were merged without waiting for CI and broke 6 of 251 tests (DEF-07). It led to the protected branch.

**Installation:** [README](../README.md) and [deployment guide](deployment.md).

| Check | Result |
|---|---|
| README followed by a person outside the team | Worked in about 15 minutes, on Mehmet's computer |
| Setup on Ensar's computer, which had no Docker before | Worked, carried out by Claude |
| Installation by hand on a new computer by someone who did not write the guide | **Not done** |
| Backup, upgrade over three migrations and rollback | Worked in GitHub Actions |

The rollback test found a real problem: without restoring the backup, the old version starts but some pages no longer open. The guide now explains this ([independent-setup.md](independent-setup.md)).

## 7. Process and Learning

### 7.1 Kanban

The team chose Kanban because the course topic is itself a flow of requests and the team has four members. The reasons were not written down at the start.
The [policy](kanban-policy.md) allows 3 cards in progress and 2 in review. The [measures](flow-metrics.md) come from the Jira history:

| Measure | Until 29 December | 30 December |
|---|---|---|
| Highest number of cards in progress | 5 | 3 |
| Wait from finished work to a closed card | 46 hours (median) | 4 minutes or less (2 cards) |
| Merged pull requests with an approval | 0 of 10 | 15 of 16 |
| Time until a review | No reviews | 31 minutes (median) |

**Main finding:** finished work waited for the board, not for people. For example, KAN-21 was on `main` on 16 December but stayed open until 23 December.

### 7.2 Improvements

| Problem | Change | Result |
|---|---|---|
| No reviews, broken `main` | Protected branch, one approval and three green checks | No failed run on `main` since then |
| Rules checked only the role, not the person | Tests with a second user for every rule | 12 new tests, two gaps closed |
| Cards moved in batches | Limits, and cards move with the work | Waiting time fell from days to minutes |

Details: [process-improvement.md](process-improvement.md)

### 7.3 Defects

| Defect | Cause | What changed |
|---|---|---|
| Users could change the notifications of others (DEF-02) | The query used only the number of the notification | Queries include the user; tests with a second user |
| Times were three hours early (DEF-05) | The container ran in UTC | Time zone setting; CI compares the shown time |
| Merges broke `main` (DEF-07) | Conflicts resolved wrongly, CI not awaited | Protected branch |
| The tag v1.0.0 cannot be built (DEF-08) | The tag was set while CI was red | Tags only on green commits |

All eight defects: [defect-log.md](defect-log.md)

### 7.4 What We Learned

- **Records have to be made when the work happens.** Several documents were written afterwards and contained claims without evidence. Finding and correcting them cost more time than writing them down at the start would have.
- **Checking a role is not enough.** Most security gaps were missing checks of the person.
- **A real person finds other things than a test.** The client questioned a rule that all tests confirmed.
- **AI makes code quickly, but it also makes convincing mistakes.** The protected branch and the reviews caught what the prompts did not.

## 8. Deviations from the Plan

| Plan | What happened |
|---|---|
| Reviews from the first week | Only since 30 December |
| Limits on the board from the start | Switched on 30 December |
| Regular client feedback | One session with a role-player on 30 December |
| TDD for all core rules | Individual cycles only on 30 December |
| Caching (KAN-24) | Deferred; the measured queries do not need it |
| First response deadline | Deferred, although the course topic names response deadlines; the client would like to have it |
| Email deferred by the course topic | Built as an option, off by default |

## 9. Known Limitations

| Limitation | Effect |
|---|---|
| No deadline for the first response | A request can wait unnoticed until 75% of its time has passed |
| Escalation runs only when a manager starts it | Late requests are not raised automatically |
| No filter on the request lists | Users can only page through long lists |
| Spring Boot 3.5 gets no more free updates; 5 critical findings are accepted because they do not affect the application | A move to Spring Boot 4 is needed for long-term use |
| Notes on resolutions are not in the audit log, and its details are in English | The history is incomplete in this point |
| Not tested: many users at the same time, a real mail server, the PowerShell script | No statement about them is possible |

The complete list is in the [SRS, section 9](SRS.md).

## 10. Contributions

| Member | Requirements | Implementation | Tests | Reviews |
|---|---|---|---|---|
| **Mehmet** | Access and role rules, priority rule, client session | Domain model, workflow, SLA, security, reports, access rules | Unit and integration tests, smoke test in CI, cycles 1 and 5 | #23, #25 |
| **Burakhan** | UI and accessibility criteria | Profile page, page design, Turkish names, first user guide | Playwright and accessibility tests, cycle 4 | #14, #16, #17, #20 to #22, #24, #28, #29 |
| **Utku** | Traceability of defects | Email and deadline notifications, version check | Workflow, performance and regression tests, coverage, cycle 2 | #19, #29 to #31; comments on #11 to #15 |
| **Ensar** | SRS, comparison with the topic, cards KAN-33 to KAN-52 | Docker, migrations, deployment scripts, security scans, API pages, monitoring, breach record | Deployment tests, cycle 3 | #18 |

Commits, details and estimated hours are on the page of each member in [contributors](contributors). Reviews: [pr-review-records.md](pr-review-records.md).
The wording of many reviews was prepared with AI tools. The reviewers state whether they ran the application or only read the change.

## 11. Use of AI Tools

AI tools wrote a large part of the code, the tests and the documents, including this report.

| Member | Tool | Used for |
|---|---|---|
| Mehmet | Claude | Code, tests, CI, documents, board updates, preparing reviews |
| Burakhan | Claude | Interface, accessibility checks, TDD cycle, user guide |
| Utku | ChatGPT | Regression tests, TDD cycle, technical review of #19 |
| Ensar | Claude | Documents, CI and deployment, TDD cycle, setup |

**How results were checked:** CI on every pull request, tests in the browser by the members, and reviews since 30 December.

**Important corrections:** a wrong merge that broke `main` (DEF-07), a first proposal for the deadline rule that Mehmet rejected, and documents with invented or outdated statements about interviews, reviews and measures.

## 12. Quick Start

1. Install Docker and clone the repository.
2. Run `docker compose up --build` and open `http://localhost:8080`.
3. Sign in with the password `password123`: `ahmet.yilmaz` (employee), `elif.demir` (technician) or `zeynep.kaya` (manager).
4. Open a request as Ahmet, assign it to Elif as Zeynep, solve it as Elif, and close it as Ahmet.

The [user guide](user-guide.md) explains every page. All evidence is listed in the [evidence index](evidence-index.md).

## Appendix: Diagrams

The same diagrams are in [docs/diagrams](diagrams).

### A.1 Use Cases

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

Rules for a single request, for example "only the assigned technician", are in SRS section 3.

### A.2 Domain Model

```mermaid
classDiagram
    class User {
        -Long id
        -String username
        -String password
        -String fullName
        -Role role
        -String notificationEmail
        -Boolean emailNotificationsEnabled
        +getId() Long
        +getUsername() String
        +getRole() Role
    }

    class ServiceRequest {
        -Long id
        -RequestCategory category
        -String description
        -RequestStatus status
        -Priority priority
        -SlaStatus slaStatus
        -LocalDateTime slaDeadline
        -LocalDateTime slaStartedAt
        -String resolutionNotes
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
        -LocalDateTime resolvedAt
        -LocalDateTime closedAt
        -int reopenCount
        -long version
        -User requester
        -User assignedTechnician
        +getId() Long
        +getStatus() RequestStatus
        +getPriority() Priority
    }

    class AuditLog {
        -Long id
        -AuditAction action
        -String entityType
        -Long entityId
        -String oldValue
        -String newValue
        -String details
        -User performedBy
        -LocalDateTime performedAt
    }

    class Notification {
        -Long id
        -NotificationType type
        -String title
        -String message
        -boolean read
        -LocalDateTime createdAt
        -LocalDateTime readAt
        -User recipient
        -ServiceRequest relatedRequest
    }

    class Comment {
        -Long id
        -String content
        -boolean internal
        -LocalDateTime createdAt
        -LocalDateTime updatedAt
        -User author
        -ServiceRequest serviceRequest
    }

    class Role {
        <<enumeration>>
        EMPLOYEE
        TECHNICIAN
        MANAGER
    }

    class RequestStatus {
        <<enumeration>>
        OPEN
        IN_PROGRESS
        RESOLVED
        CLOSED
        REOPENED
    }

    class Priority {
        <<enumeration>>
        LOW
        MEDIUM
        HIGH
        CRITICAL
    }

    class RequestCategory {
        <<enumeration>>
        HARDWARE
        SOFTWARE
        ACCESS
        NETWORK
    }

    class SlaStatus {
        <<enumeration>>
        ON_TRACK
        AT_RISK
        BREACHED
        MET
    }

    class AuditAction {
        <<enumeration>>
        REQUEST_CREATED
        STATUS_CHANGED
        TECHNICIAN_ASSIGNED
        PRIORITY_ESCALATED
        RESOLUTION_ADDED
        SLA_BREACHED
        REQUEST_REOPENED
        COMMENT_ADDED
        ROLE_CHANGED
        PRIORITY_CHANGED
    }

    class DeadlineChoice {
        <<enumeration>>
        KEEP
        RESTART
    }

    class NotificationType {
        <<enumeration>>
        STATUS_CHANGED
        TECHNICIAN_ASSIGNED
        SLA_WARNING
        SLA_BREACHED
        COMMENT_ADDED
        REQUEST_CREATED
        PRIORITY_ESCALATED
    }

    User "1" -- "*" ServiceRequest : requester
    User "1" -- "*" ServiceRequest : assignedTechnician
    User "1" -- "*" AuditLog : performedBy
    User "1" -- "*" Notification : recipient
    User "1" -- "*" Comment : author
    ServiceRequest "1" -- "*" Notification : relatedRequest
    ServiceRequest "1" -- "*" Comment : serviceRequest
    ServiceRequest --> RequestStatus
    ServiceRequest --> Priority
    ServiceRequest --> RequestCategory
    ServiceRequest --> SlaStatus
    AuditLog --> AuditAction
    Notification --> NotificationType
    User --> Role
```

### A.3 Service Layer

```mermaid
classDiagram
    class ServiceRequestService {
        +createRequest(description, category, priority, requester) ServiceRequest
        +getVisibleTo(id, viewer) ServiceRequest
        +getAvailableTransitions(request, user) List~RequestStatus~
        +changeStatus(requestId, newStatus, userRole, performedBy) ServiceRequest
        +assignTechnician(requestId, technicianId, managerRole, manager) ServiceRequest
        +changePriority(requestId, newPriority, deadlineChoice, manager) ServiceRequest
        +addResolutionNotes(requestId, notes, author) ServiceRequest
        +refreshSlaStatuses() void
    }

    class StatusTransitionService {
        +validateTransition(current, target, userRole) void
        +validateActor(request, target, actor) void
        +mayMoveTo(request, target, actor) boolean
        +needsManagerToReopen(request, actor) boolean
        +mayWriteResolution(request, actor) boolean
        +mayView(request, viewer) boolean
        +validateAssignment(userRole) void
    }

    class SlaService {
        +calculateDeadline(createdAt, priority) LocalDateTime
        +evaluateSlaStatus(request, now) SlaStatus
    }

    class UserService {
        +register(username, password, fullName) User
        +createFirstManager(username, password) User
        +changeRole(userId, newRole, manager) User
        +updateProfile(...) void
        +changePassword(...) void
    }

    class NotificationService {
        +createNotification(...) Notification
        +notifyStatusChange(request, oldStatus, newStatus) void
        +notifyAssignment(request, technician) void
        +notifySlaWarning(request) void
        +notifySlaBreach(request) void
        +notifyPriorityEscalation(request, oldPriority, newPriority) void
        +markAsRead(notificationId, recipient) Notification
        +markAllAsRead(user) void
        +deleteNotification(notificationId, recipient) void
        +getUnreadCount(user) long
    }

    class NotificationEmailService {
        Sends an email after a notification is saved
    }

    class CommentService {
        +addComment(request, author, content, internal) Comment
        +getCommentsForRequest(request, viewerRole) List~Comment~
        +deleteComment(commentId, requestingUser) void
    }

    class EscalationService {
        +runEscalationCheck(systemUser) int
        +checkAndEscalate(request, systemUser) boolean
        +escalatePriority(request, performedBy, reason) boolean
    }

    class ReportingService {
        +getAverageCycleTime() double
        +getAverageLeadTime() double
        +getThroughput(start, end) long
        +getCurrentWip() int
        +getSlaComplianceRate() double
    }

    class AuditLogService {
        +log(action, entityType, entityId, oldValue, newValue, details, performedBy) AuditLog
        +getLogsForEntity(entityType, entityId) List~AuditLog~
        +getAllPaged(pageable) Page~AuditLog~
    }

    class SlaNotificationScheduler {
        +refresh() void
    }

    ServiceRequestService --> StatusTransitionService
    ServiceRequestService --> SlaService
    ServiceRequestService --> AuditLogService
    ServiceRequestService --> NotificationService
    CommentService --> NotificationService
    CommentService --> AuditLogService
    EscalationService --> AuditLogService
    EscalationService --> NotificationService
    UserService --> AuditLogService
    SlaNotificationScheduler --> ServiceRequestService
    NotificationService ..> NotificationEmailService : event
```

### A.4 Controller Layer

```mermaid
classDiagram
    class AuthController {
        +loginPage() String
        +registerPage() String
        +register(...) String
    }

    class DashboardController {
        +dashboard(...) String
        +kanbanBoard(...) String
    }

    class ServiceRequestController {
        +newRequestForm(...) String
        +createRequest(...) String
        +requestDetail(...) String
        +changeStatus(...) String
        +assignTechnician(...) String
        +changePriority(...) String
        +addComment(...) String
        +deleteComment(...) String
        +addResolutionNotes(...) String
    }

    class NotificationController {
        +listNotifications(...) String
        +updateEmail(...) String
        +markAsRead(...) String
        +markAllAsRead(...) String
        +deleteNotification(...) String
    }

    class ProfileController {
        +profile(...) String
        +updateProfile(...) String
        +changePassword(...) String
    }

    class ReportController {
        +reportsDashboard(...) String
        +auditLog(...) String
        +runEscalation(...) String
    }

    class UserManagementController {
        +users(...) String
        +changeRole(...) String
    }

    AuthController --> UserService
    DashboardController --> ServiceRequestService
    DashboardController --> NotificationService
    ServiceRequestController --> ServiceRequestService
    ServiceRequestController --> CommentService
    ServiceRequestController --> AuditLogService
    NotificationController --> NotificationService
    NotificationController --> UserService
    ProfileController --> UserService
    ProfileController --> NotificationService
    ReportController --> ReportingService
    ReportController --> EscalationService
    ReportController --> AuditLogService
    UserManagementController --> UserService
```

### A.5 Database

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

### A.6 Request States

```mermaid
stateDiagram-v2
    [*] --> OPEN : Request created

    OPEN --> IN_PROGRESS : Assigned technician starts work

    IN_PROGRESS --> RESOLVED : Resolution note written, work finished

    RESOLVED --> CLOSED : Requester accepts
    RESOLVED --> REOPENED : Requester rejects (3 times), then only a manager

    REOPENED --> IN_PROGRESS : Assigned technician resumes work

    CLOSED --> [*]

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

### A.7 SLA States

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

### A.8 Sequence: Request Lifecycle, with a Missing Resolution Note as the Failure Path

```mermaid
sequenceDiagram
    actor E as Employee
    actor M as Manager
    actor T as Technician
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant V as StatusTransitionService
    participant L as SlaService
    participant A as AuditLogService
    participant N as NotificationService

    E->>C: POST /requests/new
    C->>S: createRequest(description, category, priority, requester)
    S->>L: calculateDeadline(now, priority)
    S->>A: log(REQUEST_CREATED)
    C-->>E: redirect

    M->>C: POST /requests/{id}/assign
    C->>S: assignTechnician(id, technicianId, role, manager)
    S->>V: validateAssignment(role)
    S->>A: log(TECHNICIAN_ASSIGNED)
    S->>N: notifyAssignment(request, technician)
    C-->>M: redirect
    Note over S: The status stays OPEN

    T->>C: POST /requests/{id}/status (IN_PROGRESS)
    C->>S: changeStatus(id, IN_PROGRESS, role, technician)
    S->>V: validateTransition, validateActor
    S->>A: log(STATUS_CHANGED)
    S->>N: notifyStatusChange(request, OPEN, IN_PROGRESS)

    T->>C: POST /requests/{id}/resolve (resolution note)
    C->>S: addResolutionNotes(id, notes, technician)
    T->>C: POST /requests/{id}/status (RESOLVED)
    C->>S: changeStatus(id, RESOLVED, role, technician)
    S->>V: validateTransition, validateActor
    alt No resolution note
        S-->>C: InvalidTransitionException
    else Note is present
        S->>L: evaluateSlaStatus(request, now)
        S->>A: log(STATUS_CHANGED)
        S->>N: notifyStatusChange(request, IN_PROGRESS, RESOLVED)
    end

    E->>C: POST /requests/{id}/status (CLOSED or REOPENED)
    C->>S: changeStatus(id, target, role, employee)
    S->>V: validateTransition, validateActor
    Note over S: A form from an outdated page is rejected
    Note over S: After three times only a manager can choose REOPENED
    S->>A: log(STATUS_CHANGED or REQUEST_REOPENED)
    S->>N: notifyStatusChange(request, RESOLVED, target)
```

### A.9 Sequence: Notifications

```mermaid
sequenceDiagram
    participant SRS as ServiceRequestService
    participant NS as NotificationService
    participant DB as PostgreSQL
    participant UI as Thymeleaf UI
    actor U as User

    SRS->>NS: createNotification(type, recipient, request)
    NS->>NS: buildTitle(type)
    NS->>NS: buildMessage(type, request)
    NS->>DB: save(notification) [read=false]
    NS-->>SRS: notification saved

    U->>UI: Click notification icon
    UI->>NS: getUnreadNotifications(userId)
    NS->>DB: SELECT * WHERE recipient_id=? AND read=false
    DB-->>NS: notifications[]
    NS-->>UI: unread notification list
    UI-->>U: Display notification list

    U->>UI: Mark notification as read
    UI->>NS: markAsRead(notificationId, authenticatedRecipient)
    NS->>DB: SELECT WHERE id=? AND recipient_id=?
    alt Owned notification
        NS->>DB: UPDATE read=true, read_at=now()
        NS-->>UI: success
        UI-->>U: Notification marked as read
    else Missing or foreign notification
        NS-->>UI: generic not-found error (no mutation)
        UI-->>U: Notification not found
    end
```

### A.10 Sequence: Comments and Internal Notes

```mermaid
sequenceDiagram
    actor U as User
    participant C as ServiceRequestController
    participant R as ServiceRequestService
    participant CS as CommentService
    participant A as AuditLogService
    participant N as NotificationService

    U->>C: POST /requests/{id}/comments (content, internal)
    C->>R: getVisibleTo(id, user)
    C->>CS: addComment(request, author, content, internal)
    alt Internal note by an employee
        CS-->>C: rejected
    else Allowed
        CS->>A: log(COMMENT_ADDED)
        CS->>N: createNotification for the technician and, if public, the requester
        Note over CS,N: The author gets no notification
    end
    C-->>U: redirect

    U->>C: GET /requests/{id}
    C->>CS: getCommentsForRequest(request, role)
    CS-->>C: employees get public comments only
    C-->>U: request page
```

### A.11 Sequence: Sign-In

```mermaid
sequenceDiagram
    actor U as User
    participant F as RateLimitFilter
    participant S as Spring Security
    participant D as CustomUserDetailsService
    participant DB as Database

    U->>F: POST /login (username, password)
    alt Too many attempts
        F-->>U: 429 Too Many Requests
    else Within the limit
        F->>S: continue
        S->>D: loadUserByUsername(username)
        D->>DB: find user
        DB-->>D: user
        D-->>S: UserDetails
        S->>S: compare with the BCrypt hash
        alt Correct
            S-->>U: redirect to /dashboard
        else Wrong
            S-->>U: redirect to /login?error
        end
    end
```

### A.12 Sequence: Priority Change

```mermaid
sequenceDiagram
    actor M as Manager
    participant C as ServiceRequestController
    participant S as ServiceRequestService
    participant L as SlaService
    participant A as AuditLogService

    M->>C: POST /requests/{id}/priority (priority, KEEP or RESTART)
    C->>S: changePriority(id, priority, choice, manager)
    alt Not a manager, request finished, or same priority
        S-->>C: rejected
    else KEEP
        S->>A: log(PRIORITY_CHANGED, "deadline kept")
    else RESTART
        S->>L: calculateDeadline(now, priority)
        S->>L: evaluateSlaStatus(request, now)
        S->>A: log(PRIORITY_CHANGED, previous deadline and status)
    end
    C-->>M: redirect
```

### A.13 Architecture

```mermaid
graph TB
    subgraph Client["Client Layer"]
        Browser["Web Browser"]
    end

    subgraph Presentation["Presentation Layer"]
        TC["Thymeleaf Templates"]
        RL["RateLimitFilter"]
        SC["Spring Security<br/>Filter Chain"]
        XF["XssFilter"]
        subgraph Controllers["Controllers"]
            AC["AuthController"]
            DBC["DashboardController"]
            SRC["ServiceRequestController"]
            NC["NotificationController"]
            PC["ProfileController"]
            RC["ReportController"]
            UMC["UserManagementController"]
        end
    end

    subgraph Business["Business Layer"]
        subgraph Services["Services"]
            US["UserService"]
            SRS["ServiceRequestService"]
            STS["StatusTransitionService"]
            SLAS["SlaService"]
            NS["NotificationService"]
            CMS["CommentService"]
            ALS["AuditLogService"]
            ES["EscalationService"]
            RS["ReportingService"]
            SCH["SlaNotificationScheduler"]
        end
    end

    subgraph Data["Data Access Layer"]
        subgraph Repositories["Repositories (Spring Data JPA)"]
            UR["UserRepository"]
            SRR["ServiceRequestRepository"]
            ALR["AuditLogRepository"]
            NR["NotificationRepository"]
            CR["CommentRepository"]
        end
    end

    subgraph Database["Database Layer"]
        PG["PostgreSQL 16<br/>(Docker Compose)"]
        H2["H2 Database<br/>(Test)"]
    end

    Browser -->|HTTP| RL
    RL --> SC
    SC --> XF
    XF --> Controllers
    Controllers -->|Model| TC
    TC -->|HTML| Browser

    AC --> US
    DBC --> SRS
    PC --> US
    UMC --> US
    RC --> RS
    RC --> ES
    RC --> ALS
    SRC --> SRS
    NC --> NS
    SRC --> CMS

    SRS --> STS
    SRS --> SLAS
    SRS --> NS
    SRS --> ALS
    CMS --> ALS
    CMS --> NS
    SCH --> SRS
    ES --> ALS
    ES --> NS
    US --> ALS
    ES --> SRR
    RS --> SRR

    US --> UR
    SRS --> SRR
    ALS --> ALR
    NS --> NR
    CMS --> CR

    Repositories -->|JPA/Hibernate| PG
    Repositories -.->|Test Profile| H2
```

### A.14 Component Dependencies

```mermaid
graph LR
    subgraph Core["Core Components"]
        SRS["ServiceRequestService"]
        STS["StatusTransitionService"]
        SLAS["SlaService"]
    end

    subgraph Support["Support Components"]
        NS["NotificationService"]
        CMS["CommentService"]
        ALS["AuditLogService"]
    end

    subgraph Security["Security"]
        SC["SecurityConfig"]
        US["CustomUserDetailsService"]
    end

    SRS --> STS
    SRS --> SLAS
    SRS --> NS
    SRS --> ALS
    CMS --> NS
    CMS --> ALS
    SC --> US

    style SRS fill:#4a90d9,color:#fff
    style STS fill:#7ab648,color:#fff
    style SLAS fill:#7ab648,color:#fff
    style NS fill:#f5a623,color:#fff
    style CMS fill:#f5a623,color:#fff
    style ALS fill:#d0021b,color:#fff
    style SC fill:#9b59b6,color:#fff
    style US fill:#9b59b6,color:#fff
```

### A.15 Deployment

```mermaid
graph TB
    subgraph Client["Client"]
        Browser["Web Browser<br/>Chrome / Firefox / Safari"]
    end

    subgraph DockerHost["Docker Host"]
        subgraph AppContainer["App Container"]
            SB["Spring Boot 3.5.16<br/>Java 17 (Temurin)<br/>Embedded Tomcat"]
            TH["Thymeleaf<br/>Template Engine"]
            SS["Spring Security<br/>BCrypt Encoder"]
            JPA["Spring Data JPA<br/>Hibernate ORM"]
        end
        subgraph DBContainer["DB Container"]
            PG["PostgreSQL 16<br/>Port: 5432"]
            VOL[("Data Volume<br/>pgdata")]
        end
    end

    subgraph CI["CI/CD Pipeline"]
        GH["GitHub Repository<br/>mehmetusta03/it-helpdesk"]
        GA["GitHub Actions<br/>CI Workflow"]
        MVN["Maven Build<br/>+ JaCoCo Coverage"]
    end

    Browser -->|HTTP :8080| SB
    SB --> TH
    SB --> SS
    SB --> JPA
    JPA -->|JDBC :5432| PG
    PG --- VOL

    GH -->|push to main| GA
    GA --> MVN
    MVN -->|test report| GA

    style SB fill:#4a90d9,color:#fff
    style PG fill:#336791,color:#fff
    style GA fill:#2088FF,color:#fff
    style GH fill:#24292e,color:#fff
```

### A.16 Docker Compose

```mermaid
graph LR
    subgraph compose["docker-compose.yml"]
        subgraph app["app service"]
            A1["built from Dockerfile"]
            A2["port: 8080:8080"]
            A3["depends_on: db"]
            A4["settings from .env"]
        end
        subgraph db["db service"]
            D1["image: postgres:16-alpine"]
            D2["port: 5432:5432"]
            D3["volume: pgdata:/var/lib/postgresql/data"]
            D4["env: POSTGRES_DB=ithelpdesk"]
        end
    end

    app -->|JDBC| db
```

### A.17 CI Pipeline

```mermaid
graph LR
    A["Pull request<br/>or push to main"] --> B["Build, tests,<br/>JaCoCo report"]
    B --> C["Docker image<br/>build check"]
    B --> D["Smoke test:<br/>Docker Compose, update of a filled database,<br/>request lifecycle, browser tests"]
    A --> S["Security scan:<br/>Gitleaks, CodeQL, Trivy"]
    C --> G{"Checks green and<br/>one approval?"}
    D --> G
    G -->|Yes| M["Merge possible"]
    G -->|No| X["Merge blocked"]
```
