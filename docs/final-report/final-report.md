# IT Help Desk and Service Request Workflow: Final Project Report

| | |
|---|---|
| **Course** | Software Engineering, Fall 2026 |
| **University** | Manisa Celal Bayar University, Computer Engineering |
| **Team** | Group 4 / Team 37 |
| **Topic** | Topic 4: IT Help Desk and Service Request Workflow |
| **Method** | Kanban |
| **Revision described** | `003d3ce`, 29 December 2026: `main` at `cf15c6e` plus pull request 10, which is not merged yet |
| **Release tag** | **[TEAM TO COMPLETE: no tag exists yet; add the tag and commit that will be assessed]** |

**How to read this report.** Statements about the product were checked against the source code at the revision above. They become true for `main` only when pull request 10 is merged. Test and coverage figures come from a full `mvn -B clean verify` run of that revision. Process statements come from the Git history, GitHub Actions and the Jira board. Where no record exists, the report says so. Text marked **[TEAM TO COMPLETE]** or **[TEAM TO CONFIRM]** must be resolved by the team before submission.

## 1. Product scope

### 1.1 Problem and purpose

Support requests that arrive by phone, e-mail or in person are hard to prioritise and easy to lose. The product gives an IT unit one place where employees open requests, technicians work on them, and managers assign work and follow deadlines.

### 1.2 Core capabilities

| # | Capability | What it does |
|---:|---|---|
| 1 | Request intake and classification | An employee submits a description, a category (HARDWARE, SOFTWARE, ACCESS, NETWORK) and a priority |
| 2 | Assignment and status workflow | A manager assigns a technician; the request moves through a controlled set of states, each open only to the people involved |
| 3 | SLA tracking and escalation | Each priority has a first-response and a resolution deadline; requests at risk can be raised to a higher priority |
| 4 | Dashboard, Kanban board and reports | Role-based lists, a board by status, and flow and SLA figures for managers |
| 5 | Communication | Comments, internal notes and in-app notifications |
| 6 | Audit history | A record of who changed what, and when |

### 1.3 Outside the core scope

- **E-mail notification is optional and off by default.** The course guide suggests deferring external e-mail integration for this topic. The team implemented it as an extension. No e-mail is sent unless an administrator sets `HELPDESK_MAIL_ENABLED=true` and a sender address, and the user has saved an e-mail address. The core workflow does not depend on it. Delivery through a real SMTP server has not been tested.
- **Prometheus and Grafana are optional.** They start only with `COMPOSE_PROFILES=monitoring`.
- **Not in scope:** multiple organisations (multi-tenancy), automatic diagnosis, a public REST API and a production launch.
- **Not delivered:** caching, and a filter control on the request lists (section 9).

### 1.4 Client, stakeholders and feedback

The course guide names a university IT unit as the client for this topic. `docs/customer-feedback.md`, added on 29 December, lists ten comments from two demo rounds. It names no participants and gives no exact dates, and one item, a date filter, is marked as fixed although no page has such a filter. The repository contains no other record of a client meeting, an independent requirements review or an acceptance decision. This report therefore makes no claim about client feedback until the team confirms the record (section 7.7).

| Item | Record |
|---|---|
| Client or simulated client: name and role | **[TEAM TO COMPLETE]** |
| Feedback sessions: date, participants, findings, decisions | **[TEAM TO COMPLETE]** |
| Independent requirements review: reviewer, date, issues | **[TEAM TO COMPLETE]** |
| Client acceptance: date, result, open points | **[TEAM TO COMPLETE]** |

### 1.5 Team

| Name | Student ID | Role | GitHub |
|---|---|---|---|
| Mehmet Usta | 220315026 | Project leader, full-stack developer | `mehmetusta03` |
| Ruhi Ensar Baştopçu | 220315055 | DevOps and documentation engineer | `Ensar514` |
| Burakhan Gültoplar | 220315020 | Frontend developer, UI/UX | `Burakhan7` |
| Utku Yüksel | 220315027 | Backend developer, test engineer | `YUKSELutku` |

## 2. Functional behaviour

The full requirements are in the SRS (`docs/SRS.md`). This section describes what the delivered code does.

### 2.1 Roles

| Role | Main permissions |
|---|---|
| EMPLOYEE | Open requests; see, comment on, close and reopen only their own requests |
| TECHNICIAN | See all requests; start and resolve requests assigned to them; write resolution notes on those and internal notes |
| MANAGER | See and process all requests, assign technicians, change user roles, view reports and the audit log, run the escalation check |

Pages under `/manager/**` require the MANAGER role. Other rules are checked in the controllers and services.

**Accounts.** Registration always creates an EMPLOYEE. The form has no role field, a request that names another role is rejected, and the server requires a password of at least eight characters. If no manager exists, the application creates the first one at startup from `HELPDESK_ADMIN_USERNAME` and `HELPDESK_ADMIN_PASSWORD`. A manager then gives other users their roles on `/manager/users`, but cannot change their own role. A role change ends the open sessions of that user. A manager cannot create, edit or remove accounts in other ways.

### 2.2 Request lifecycle

A request starts as OPEN. It has a description of up to 255 characters, but no separate title field. The code accepts only these transitions:

| From | To | Who may do it |
|---|---|---|
| OPEN | IN_PROGRESS | Assigned technician or a manager |
| IN_PROGRESS | RESOLVED | Assigned technician or a manager |
| RESOLVED | CLOSED | Requester or a manager |
| RESOLVED | REOPENED | Requester or a manager |
| REOPENED | IN_PROGRESS | Assigned technician or a manager |

CLOSED is final. There is no cancellation from OPEN to CLOSED and no return from IN_PROGRESS to OPEN. Assigning a technician does not change the status; the technician starts the work as a separate step.

Two further conditions apply to every role, including managers:

- **Resolution note.** A request cannot become RESOLVED without a note that is not blank. Reopening clears the note, so the next solution needs a new one. The old note stays in the audit log.
- **Reopening limit.** A request can be reopened at most three times. A fourth attempt is rejected, the request stays RESOLVED, and a new request is needed.

The course names these kinds of rules but gives no values. The limit of three and the response times in section 2.3 are choices that the team and the client role-player still have to confirm.

### 2.3 SLA tracking

| Priority | First response | Resolution |
|---|---:|---:|
| CRITICAL | 30 minutes | 4 hours |
| HIGH | 1 hour | 8 hours |
| MEDIUM | 4 hours | 24 hours |
| LOW | 8 hours | 72 hours |

Each deadline is the creation time plus the duration above, in calendar hours. Nights, weekends and holidays are counted.

**First response.** Starting work counts as the response, and so does a public comment by a technician or manager who is not the requester. A response exactly at the deadline is MET; a later one is BREACHED. The request page shows the result. Requests opened before this rule existed have no response deadline.

**Resolution.** The SLA status follows the time to resolution:

| SLA status | Condition |
|---|---|
| ON_TRACK | Less than 75% of the time has passed |
| AT_RISK | At least 75% has passed |
| BREACHED | 100% has passed, or the request was resolved after the deadline |
| MET | The request was resolved by the deadline |

A scheduled task re-evaluates unresolved requests every 60 seconds by default and notifies the assigned technician when a request becomes AT_RISK or BREACHED.

### 2.4 Priority-based escalation (change challenge)

This is the change challenge suggested for Topic 4. The rule raises the priority by one level, from LOW to MEDIUM to HIGH to CRITICAL, for an unresolved request that is:

- AT_RISK and has no assigned technician, or
- BREACHED.

CRITICAL stays CRITICAL. A manager starts the check from the reports page. It does not run automatically, and there is no request-and-approval procedure. Each change is written to the audit log and the requester and technician are notified. CRITICAL requests that have breached their SLA are listed on the manager's reports page.

### 2.5 Notifications, comments and audit log

- **Notifications.** The application creates in-app notifications for status changes, assignment, SLA risk and breach, priority escalation and comments. Users can read, mark as read and delete only their own notifications.
- **Comments.** Comments form a chronological list, not nested threads. Technicians and managers can mark a comment as an internal note, which employees do not see. The author or a manager can delete a comment.
- **Audit log.** The application records REQUEST_CREATED, STATUS_CHANGED, REQUEST_REOPENED, TECHNICIAN_ASSIGNED, RESOLUTION_ADDED, PRIORITY_ESCALATED and COMMENT_ADDED. One further type, SLA_BREACHED, is defined but never written. Logins, registrations and role changes are not audit records; logins and role changes appear in the application log.

### 2.6 Dashboard and reports

The dashboard shows a paginated list for the user's role and the board with five status columns. Employees see only their own requests on both. The reports page shows request counts by status, priority and category, average cycle and lead time, work in progress, SLA compliance and technician workload. These figures describe support requests in the product. They do not measure the team's own process, which is covered in section 7.

## 3. Architecture and design decisions

### 3.1 Technology

| Area | Choice |
|---|---|
| Language and framework | Java 17, Spring Boot 3.2.1, Spring Security, Spring Data JPA |
| User interface | Thymeleaf pages rendered on the server |
| Database | PostgreSQL 16; H2 in memory for automated tests |
| Schema management | Flyway |
| Build and tests | Maven, JUnit 5, Mockito, JaCoCo; Playwright and axe-core for browser checks |
| Packaging and CI | Docker, Docker Compose, GitHub Actions |
| API documentation | springdoc-openapi 2.5.0; disabled by the production settings |
| Monitoring | Spring Boot Actuator and Micrometer; optional Prometheus and Grafana |

### 3.2 Layers

```mermaid
flowchart TB
    B["Web browser"]
    subgraph APP["Spring Boot application"]
        F["Request chain: request ID, access log,<br/>Spring Security, XssFilter, RateLimitFilter"]
        W["Presentation: controllers and Thymeleaf pages"]
        S["Business logic: workflow, SLA, escalation,<br/>comments, notifications, reports, audit log"]
        SCH["SlaNotificationScheduler"]
        R["Data access: Spring Data JPA repositories"]
        M["NotificationEmailService (off by default)"]
        A["Actuator on port 8081"]
    end
    DB[("PostgreSQL 16, H2 in tests")]
    SMTP["SMTP server (optional)"]
    B -->|"HTTP 8080"| F --> W --> S --> R --> DB
    SCH -->|"every 60 s"| S
    S -.->|"after commit"| M -.-> SMTP
    A --> R
```

*Figure 1. Layers and external interfaces.*

| Layer | Responsibility |
|---|---|
| Presentation | Reads form data, calls services and returns HTML pages or redirects |
| Business logic | Owns the rules and the transaction boundary; writes audit records |
| Data access | Queries, paging and persistence |

The application serves HTML pages and accepts form posts. It is not a REST API, although the endpoints are described with OpenAPI.

### 3.3 Main decisions and trade-offs

| Decision | Reason | Trade-off |
|---|---|---|
| Versioned Flyway migrations replace automatic Hibernate schema updates (`daa5f2d`) | Schema changes become reviewable and repeatable. Tests build their schema from the same scripts. The earlier `data.sql` seed did not run on PostgreSQL | Every entity change needs a new migration. Returning to an older version does not undo a migration |
| E-mail is sent only after the database transaction commits (`5da89c5`) | A rolled-back change never sends a message, and an SMTP failure does not undo the user's work | A failed message is logged but not sent again |
| Health and metrics use a separate, unpublished port, 8081 (`f490c46`) | Monitoring works without a user account, while the port stays closed to the outside | Operators must never publish this port |
| Request and comment rules read the time from an injected `Clock` (`42068c4`) | Tests can set the time and check exact limits, such as a response at the deadline and one second later | Audit records, notifications and reports still read the system clock directly |
| Rules about people and conditions are in one class, `StatusTransitionService` | The service enforces the rule and the page offers only the allowed next states, from the same code | The class now depends on the request and user entities |

### 3.4 Security measures

| Measure | What is implemented |
|---|---|
| Authentication | Form login with server-side sessions; passwords stored with BCrypt |
| Authorization | URL rules, role checks, and checks of the relation to the request (requester or assigned technician) in the services. `@PreAuthorize` is not used |
| Input validation | Bean Validation constraints on entities and on profile methods, plus explicit checks. `@Valid` form objects are not used |
| CSRF | Tokens are required for every form post |
| XSS | Thymeleaf escapes output; a filter also removes script tags, quoted event handlers and `javascript:` text |
| Rate limiting | 100 requests per minute per IP address, held in memory. It does not cover login attempts (section 9) |
| Headers and sessions | `nosniff`, same-origin framing, HSTS over HTTPS, and at most three sessions per user |
| Automated scanning | Gitleaks, CodeQL and Trivy in GitHub Actions |

## 4. UML models

Text versions of the models are kept in `docs/diagrams/`; pull request 8 updates them to the same rules. The figures below follow the code at the revision on page 1.

### 4.1 Use case diagram

![Use case diagram: six actors and eighteen use cases inside the system boundary](images/use-case.png)

*Figure 2. Actors and use cases. An actor with a hollow arrow inherits all use cases of the actor it points to. Employees act only on their own requests; technicians start and resolve only requests assigned to them.*

### 4.2 Class diagram

```mermaid
classDiagram
    direction TB
    class User {
        username
        fullName
        role : Role
        notificationEmail
        emailNotificationsEnabled
    }
    class ServiceRequest {
        description
        category : RequestCategory
        priority : Priority
        status : RequestStatus
        slaStatus : SlaStatus
        slaDeadline
        responseDeadline
        firstRespondedAt
        reopenCount
        resolutionNotes
        createdAt
        resolvedAt
        closedAt
    }
    class Comment {
        content
        internal
        createdAt
    }
    class Notification {
        type : NotificationType
        title
        message
        read
    }
    class AuditLog {
        action : AuditAction
        entityType
        entityId
        oldValue
        newValue
        performedAt
    }
    User "0..1" --> "0..*" ServiceRequest : requester
    User "0..1" --> "0..*" ServiceRequest : assigned technician
    User "1" --> "0..*" Comment : author
    User "1" --> "0..*" Notification : recipient
    User "0..1" --> "0..*" AuditLog : performed by
    ServiceRequest "1" --> "0..*" Comment : has
    ServiceRequest "0..1" --> "0..*" Notification : concerns
```

*Figure 3. Core domain. The audit log refers to a request by entity type and ID, not by a foreign key, so its records do not depend on the request table.*

| Enumeration | Values |
|---|---|
| Role | EMPLOYEE, TECHNICIAN, MANAGER |
| RequestCategory | HARDWARE, SOFTWARE, ACCESS, NETWORK |
| Priority | LOW, MEDIUM, HIGH, CRITICAL |
| RequestStatus | OPEN, IN_PROGRESS, RESOLVED, CLOSED, REOPENED |
| SlaStatus | ON_TRACK, AT_RISK, BREACHED, MET |

### 4.3 Database model

```mermaid
erDiagram
    users ||--o{ comments : writes
    users ||--o{ notifications : receives
    users |o--o{ service_requests : opens
    users |o--o{ service_requests : "is assigned"
    users |o--o{ audit_logs : performs
    service_requests ||--o{ comments : has
    service_requests |o--o{ notifications : concerns
    users {
        bigint id PK
        varchar username UK
        varchar password
        varchar role
    }
    service_requests {
        bigint id PK
        varchar description
        varchar status
        varchar priority
        timestamp sla_deadline
        timestamp response_deadline
        timestamp first_responded_at
        integer reopen_count
        bigint requester_id FK
        bigint assigned_technician_id FK
    }
    comments {
        bigint id PK
        text content
        boolean internal
        bigint author_id FK
        bigint service_request_id FK
    }
    notifications {
        bigint id PK
        varchar type
        boolean read
        bigint recipient_id FK
        bigint related_request_id FK
    }
    audit_logs {
        bigint id PK
        varchar action
        varchar entity_type
        bigint entity_id
        bigint performed_by_id FK
    }
```

*Figure 4. The five tables with their main columns. Migration V1 creates them; V2 adds `reopen_count`, V3 adds the two response columns, and V4 fills the counter from the audit log.*

### 4.4 Sequence: create and assign a request

```mermaid
sequenceDiagram
    actor E as Employee
    actor M as Manager
    participant C as ServiceRequest<br/>Controller
    participant S as ServiceRequest<br/>Service
    participant H as SlaService and<br/>StatusTransitionService
    participant A as AuditLog<br/>Service
    participant N as Notification<br/>Service
    E->>C: POST /requests/new
    C->>S: createRequest(...)
    S->>H: calculateDeadline
    H-->>S: resolution deadline
    S->>S: set response deadline,<br/>save (OPEN, ON_TRACK)
    S->>A: REQUEST_CREATED
    S-->>C: saved request
    C-->>E: 302 to /dashboard
    M->>C: POST /requests<br/>/{id}/assign
    C->>S: assignTechnician(...)
    S->>H: validateAssignment
    S->>S: save technician,<br/>status unchanged
    S->>A: TECHNICIAN_ASSIGNED
    S->>N: notify technician and requester
    S-->>C: updated request
    C-->>M: 302 to the request
```

*Figure 5. Creating a request does not create a notification. Assignment notifies both people but leaves the status unchanged.*

### 4.5 Sequence: change status, including the rejected path

```mermaid
sequenceDiagram
    actor T as Technician
    participant C as ServiceRequest<br/>Controller
    participant S as ServiceRequest<br/>Service
    participant V as StatusTransition<br/>Service
    participant L as SlaService
    participant A as AuditLog<br/>Service
    participant N as Notification<br/>Service
    T->>C: POST /requests/{id}<br/>/status (RESOLVED)
    C->>S: changeStatus(...)
    S->>S: load request
    S->>V: validateTransition, validateActor,<br/>validateConditions
    alt Transition, person or missing note rejected
        V-->>S: exception
        S-->>C: nothing saved
        C-->>T: 302 with an<br/>error message
    else Allowed
        S->>L: evaluateSlaStatus
        L-->>S: MET or BREACHED
        S->>S: save status, time<br/>and SLA result
        S->>A: STATUS_CHANGED
        S->>N: notify requester and technician
        S-->>C: updated request
        C-->>T: 302 with a<br/>success message
    end
```

*Figure 6. The checks run in this order: is the transition allowed, may this person do it, and are the note and the reopening limit in order. The failure path keeps the stored request unchanged.*

### 4.6 Sequence: notification and optional e-mail

```mermaid
sequenceDiagram
    actor U as User
    participant S as Calling<br/>service
    participant N as Notification<br/>Service
    participant DB as Database
    participant M as NotificationEmail<br/>Service
    participant X as SMTP server
    S->>N: createNotification(...)
    N->>DB: save notification (unread)
    opt Recipient has an address and allows e-mail
        N-)M: e-mail event, delivered after commit
        Note over M: Exists only when<br/>HELPDESK_MAIL_ENABLED=true
        M->>X: request number,<br/>event type
    end
    U->>N: mark as read or delete (id)
    N->>DB: find by id and recipient
    alt Notification belongs to the user
        N->>DB: update or delete
        N-->>U: success message
    else Missing or belongs to someone else
        N-->>U: same "not found" message, nothing changed
    end
```

*Figure 7. The notification page calls the service through `NotificationController`, omitted here for readability.*

### 4.7 Sequence: comment and internal note

```mermaid
sequenceDiagram
    actor U as User
    participant C as ServiceRequest<br/>Controller
    participant K as Comment<br/>Service
    participant A as AuditLog<br/>Service
    participant N as Notification<br/>Service
    participant DB as Database
    U->>C: POST /requests/{id}/comments
    C->>K: addComment(...)
    alt Internal note written by an EMPLOYEE
        K-->>C: exception, nothing saved
        C-->>U: 302 with an error message
    else Allowed
        K->>DB: save comment
        K->>DB: record first response,<br/>if staff and public
        K->>A: log COMMENT_ADDED
        K->>N: notify others
        C-->>U: 302 with a success message
    end
    U->>C: GET /requests/{id}
    C->>K: comments for role
    K-->>C: EMPLOYEE: public only<br/>others: all comments
    C-->>U: request page
```

*Figure 8. A public comment notifies the requester and the technician; an internal note notifies only the technician. The author is never notified about their own comment. An employee who asks for another person's request is refused before these steps.*

### 4.8 Sequence: sign in

```mermaid
sequenceDiagram
    actor U as User
    participant SS as Spring Security
    participant D as CustomUserDetails<br/>Service
    participant DB as Database
    U->>SS: POST /login (username, password)
    SS->>D: loadUserByUsername(username)
    D->>DB: find user
    DB-->>D: user or nothing
    D-->>SS: user details or exception
    SS->>SS: compare password with BCrypt hash
    alt Credentials correct
        SS-->>U: session cookie, 302 to /dashboard
    else Credentials wrong
        SS-->>U: 302 to /login?error
    end
```

*Figure 9. Spring Security handles the form post; no application controller receives the password.*

### 4.9 State diagrams

```mermaid
stateDiagram-v2
    direction TB
    [*] --> OPEN : request created
    OPEN --> IN_PROGRESS : work started
    IN_PROGRESS --> RESOLVED : resolved, with a note
    RESOLVED --> CLOSED : closed
    RESOLVED --> REOPENED : reopened, at most 3 times
    REOPENED --> IN_PROGRESS : work resumed
    CLOSED --> [*]
```

*Figure 10. Request lifecycle. Any other transition is rejected.*

```mermaid
stateDiagram-v2
    direction LR
    [*] --> ON_TRACK : request created
    ON_TRACK --> AT_RISK : 75% of time used
    ON_TRACK --> MET : resolved by deadline
    AT_RISK --> BREACHED : 100% of time used
    AT_RISK --> MET : resolved by deadline
    MET --> ON_TRACK : request reopened
    BREACHED --> ON_TRACK : request reopened
```

*Figure 11. SLA status, main paths. Reopening first resets the status to ON_TRACK. The next refresh evaluates it again from the original creation time, so an old request can return directly to BREACHED.*

### 4.10 Deployment

```mermaid
flowchart TB
    U["Browser"] -->|"8080"| APP
    subgraph HOST["Docker host, Docker Compose"]
        APP["app: Spring Boot, Java 17"]
        DB[("db: PostgreSQL 16")]
        subgraph OPT["Optional monitoring profile"]
            PR["prometheus: 127.0.0.1:9090"]
            GR["grafana: 127.0.0.1:3000"]
        end
        APP -->|"5432"| DB
        APP ---|"8081, read by Prometheus"| PR
        PR ---|"read by Grafana"| GR
    end
    APP -.->|"off by default"| SM["SMTP server"]
```

*Figure 12. Containers and ports. In production, `docker-compose.prod.yml` closes the database port to the outside.*

### 4.11 How the models relate to the requirements

| Model | Requirements | What changed as the design evolved |
|---|---|---|
| Use cases | All FR groups | Profile and notification use cases were added in Week 4, role management with pull request 10 |
| Class and database model | FR-10 to FR-15, FR-28, FR-44, FR-45, FR-80 to FR-124 | Notification and Comment were added in Week 4, then the e-mail preferences on User. The reopening counter and response times came with pull request 10 |
| Create and change-status sequences | FR-10, FR-11, FR-20 to FR-31, FR-40 to FR-45 | An earlier version showed cancellation and an automatic status change on assignment. The code never had either, so both were removed |
| Notification sequence | FR-90 to FR-97, FR-110 to FR-115 | The ownership check was added after the Week 6 defect |
| State diagrams | FR-20 to FR-28, FR-42 | Two transitions that the code rejects were removed; the note and the reopening limit were added |

## 5. Testing

### 5.1 Results

A complete run of `mvn -B clean verify` at `003d3ce` on 29 December 2026 gave:

| Measure | Result | Target |
|---|---:|---:|
| Tests passed | 240 of 240 | All |
| Test classes | 35 | |
| Line coverage | 95.3% (1,186 of 1,245) | 80% |
| Branch coverage | 85.0% (340 of 400) | None set |

Coverage was measured with JaCoCo over the whole application, with no exclusions configured. The run recorded in pull request 10 gave 95.5%. Such small differences can come from code that depends on elapsed time, such as the one-minute window of the rate limit filter. CI run 55 for this revision passed. For comparison, `eba8bbb` has 187 tests and 93.4% line coverage. **`main` itself does not pass at `cf15c6e`:** two of its new test classes do not compile, and pull request 10 corrects them (section 6.1).

| Package | Line coverage |
|---|---:|
| `controller` | 99.1% |
| `monitoring` | 98.1% |
| `service` | 96.3% |
| `model` | 94.7% |
| `config` | 91.9% |
| `exception` | 56.2% |

The `exception` package contains only 16 lines. Several handlers in it are not reached by tests, because controllers catch most rule violations themselves.

### 5.2 Types of test

| Type | Tests | Examples |
|---|---:|---|
| Unit tests without a Spring context | 118 | State transitions, SLA limits, escalation, comments, reports |
| Full application tests | 108 | Complete request workflow, the rules of sections 2.1 to 2.3, security, pagination, notifications, monitoring |
| Persistence tests | 5 | Repository queries, stored audit history, two query performance tests |
| Web layer tests | 9 | Registration form binding, role check at registration, resolution without a note, error handling |

In addition, the Week 5 report records a Playwright run with 78 passed and 2 skipped tests in five browser profiles, with no axe-core violations. That run covers the Week 5 revision. Browser tests are not part of the CI pipeline.

### 5.3 Performance check

The performance tests load 1,000 synthetic requests into H2 and measure two paged queries 30 times each, one after the other, after five warm-up rounds.

| Query | p95 in the Week 6 report | p95 in the run for this report | Limit |
|---|---:|---:|---:|
| Filtered request list | 0.99 ms | 3.22 ms | 500 ms |
| Technician queue | 1.58 ms | 6.12 ms | 500 ms |

The figure 1,000 is the number of stored records, not the number of simultaneous users. No concurrency, load or PostgreSQL performance test was carried out.

### 5.4 Test-driven development

The team planned to use Red-Green-Refactor cycles for the business rules. Two sets of cycles exist, both from the last week. An earlier record, the Week 6 regression report, describes three tests that first failed because of two real defects, but tests and fixes share one commit (`eba8bbb`).

**Cycles on `main`.** Commit `da979ec` adds five test classes and commit `99f703e` adds the code. The commit message assigns the cycles to the members:

| Cycle | Rule | Member named in the commit message |
|---:|---|---|
| 1 | A resolution note is required | Mehmet Usta |
| 2 | At most three reopenings | Burakhan Gültoplar |
| 3 | No registration as MANAGER | Utku Yüksel |
| 4 | Reopening counter on the request | Ruhi Ensar Baştopçu |
| 5 | Resolution note, checked at the controller | Mehmet Usta |

These cycles are weak evidence as they stand:

- Both commits come from one account and are seven seconds apart.
- At `da979ec` the test code does not compile, partly because of a wrong import. No test ran, so no test failed for the intended reason.
- The import was still wrong at `99f703e`, so the Green result could not be shown either. The five classes run and pass only after the corrections in pull request 10, which changed four of them.

**[TEAM TO CONFIRM: did each named member write their cycle? If so, add the real Red and Green output. If not, each member still needs an own cycle.]**

**Cycles in pull request 10.** This pull request contains eight cycles with a failing-test commit followed by its fix. For this report, each Red commit was checked out again and its test class was run. The failures are failed assertions, not compilation errors.

| Rule | Red commit | Failed tests | Green commit |
|---|---|---:|---|
| Controlled clock | `97ee061` | 4 of 4 | `42068c4` |
| Who may change a status (KAN-35) | `90859cd` | 6 of 11 | `a25fb45` |
| Who may see a request (KAN-36) | `055fdb1` | 3 of 15 | `6f49109` |
| Resolution note (KAN-34) | `095fabf` | 4 of 19 | `bd0f43b` |
| Reopening limit (KAN-33) | `2a7b8a6` | 2 of 21 | `03d8f1f` |
| First response (KAN-38) | `8efedc0` | 5 of 26 | `9831caf` |
| Registration (KAN-37) | `72b54b0` | 4 of 4 | `5890bf7` |
| First manager and roles (KAN-37) | `cd8cd69` | 6 of 8 | `d64cc6c` |

**These cycles were written by Claude at the request of Ruhi Ensar Baştopçu. They are not the individual TDD work of any team member.** The Red commits were run locally and have no CI run of their own. There are no separate Refactor commits. The reopening cycle was written with a limit of two; merge commit `003d3ce` raises it to three to match `main`. The history stays visible only if the pull request is merged with a merge commit and not squashed.

| Required evidence | Status |
|---|---|
| At least one cycle written by each member, with Red and Green revisions and output | **[TEAM TO COMPLETE: list the work item, Red commit, Green commit, output and author of each cycle]** |
| Controlled fault injection for one important rule | **[TEAM TO COMPLETE: rule, fault introduced, test that failed, passing run after the fault was removed]** |

## 6. Delivery and operation

### 6.1 Continuous integration

| Workflow | Trigger | Steps |
|---|---|---|
| CI Pipeline | Push to `main` or `develop`, pull request to `main` | Build, all Maven tests, JaCoCo report, JAR artifact, then a Docker image build |
| Security Scan | The same, and every Monday | Gitleaks, CodeQL, Trivy |

The Docker job runs only if the tests pass. Reports are uploaded even after a failed test run. The image is built as a check but is not published, and deployment to a test environment is manual. The JAR artifact is kept for 14 days.

Up to run 54 on 29 December, the CI Pipeline had **40 passed, 12 failed and 2 cancelled runs**. All twelve failures were on `main`. They came from five causes:

| Runs | Date | Cause | Correction |
|---|---|---|---|
| 3, 4 | 9 December | Report calculations tried to add items to an immutable list | `970dce0`, 10 December |
| 9 to 11 | 14 December | A test did not load the new `NotificationService` dependency | `19034b5`, 16 December |
| 25 to 28 | 23 December | Five tests used an account that did not exist in the test database | `2e1415d`, 24 December |
| 39 | 28 December | A general error handler redirected unknown pages instead of returning 404 | `fd59d4b`, the same day |
| 53, 54 | 29 December | Two new test classes import a package that Spring Boot 3.2.1 does not have, so the tests do not compile | Pull request 10, not merged yet |

`main` stayed red for about 20, 46 and 23 hours in the first three cases, and for 10 minutes in the fourth. It is red again since 29 December and stays so until pull request 10 is merged. The last passing run on `main` is run 41 at `eba8bbb`.

### 6.2 Packaging and deployment

The Docker image is built in two stages, with Maven for the build and an Alpine-based Java 17 runtime. The application runs as a non-root user. Docker Compose starts PostgreSQL and the application. A production override requires a database password, closes the database port, disables the API documentation and skips the demo accounts. The scripts `deploy.sh` and `deploy.ps1` run the deployment and wait for the health check.

The deployment guide records a trial on 28 December 2026 with Linux and Docker. It covered installation, sign-in, request creation, backup and restore, and a return to the previous commit followed by an update. The rollback had no database migration between the two versions; if one exists, the backup must be restored as well. This applies to pull request 10, after which the database has migrations V2 to V4. According to that pull request, all four versions were applied in order on PostgreSQL 16, and an earlier version of the branch upgraded an existing demo database with its data kept. Not tried: `deploy.ps1`, a real SMTP server and a certificate for a real domain.

| Required evidence | Status |
|---|---|
| Setup by a person other than the original developer: name, date, environment, problems, improvements | **[TEAM TO COMPLETE]** |
| Tagged release linked to a CI run | **[TEAM TO COMPLETE]** |

### 6.3 Quick start

1. Install Docker with Docker Compose, then clone the repository.
2. Run `docker compose up --build` and open `http://localhost:8080`.
3. Use the demo accounts described in `docs/deployment.md`, or register an employee account. In production, set `HELPDESK_ADMIN_USERNAME` and `HELPDESK_ADMIN_PASSWORD` in `.env` before the first start; that manager gives other users their roles.
4. As an employee, open a request. As a manager, assign it. As the assigned technician, start it, add a resolution note and resolve it.

## 7. Process and learning

### 7.1 Method

The team chose Kanban as its single method, with four members, which is within the course range of three to five. The course guide describes this topic as particularly suitable for Kanban flow analysis.

**[TEAM TO COMPLETE: the team's own reason for choosing Kanban; none is recorded.]**

### 7.2 Workflow as planned and as used

| Point | Plan in `docs/jira-setup-guide.md` | What the Jira board shows on 28 December |
|---|---|---|
| Columns | Backlog, Ready, In Progress, Code Review, Testing, Done | To Do, In Progress, In Review, Done |
| WIP limits | Ready 4, In Progress 3, Code Review 2, Testing 2 | No limit configured |
| Compliance | Finish current work before starting more | Five cards were in In Progress together from 23 to 25 December, above the planned limit of three |
| Review step | Every change passes Code Review | None of the 29 original cards entered In Review |
| Card history | Move cards as work happens | All 29 cards were imported on 9 December; the 16 cards for Weeks 1 to 3 have no status history |

A revised policy with entry and exit rules, two WIP limits and a Definition of Done is proposed in `docs/process/kanban-policy.md` (pull request 7). It becomes the team's policy only when all four members agree. **[TEAM TO COMPLETE: date of agreement and date on which the limits were switched on.]**

### 7.3 Flow measures

Cycle time runs from the first move to In Progress to the last move to Done, including nights and weekends. The data and the calculation script are in `docs/process/`.

| Measure | Result | Based on |
|---|---|---|
| Cycle time | Median 2.0 days, mean 3.1 days, range 1.9 to 7.1 days | 9 of 29 cards |
| Throughput | 2, 7 and 4 completions in the weeks starting 14, 21 and 28 December | 13 of 29 cards |
| Work in progress | Average 2.5 cards, highest 5 | 14 to 25 December |
| Highest work item age | 7.1 days (KAN-21 and KAN-23) | 9 of 29 cards |

Cards were moved in groups, so these values describe card handling more than development effort. They are too few for a forecast.

**Bottleneck.** Finished work waited for its card to be closed. This waiting time is 89% of the measured cycle time. For example, the code for KAN-21 and KAN-23 was on `main` on 16 December, but the cards were closed on 23 December. The Week 4 report compared the board with Git and asked the owners to close the cards. The Week 5 cards then waited 0.8 to 2.0 days, but they were still moved in groups, so the evidence for an improvement is weak.

### 7.4 Integration and code review

`main` contains 57 commits. Of these, 43 were pushed directly and 14 arrived through five merged pull requests. The five pull requests have no review and no review comment, and each was merged by the person who opened it. `main` has no branch protection. Pull requests 6 (Week 6 interface polish and user guide), 7 (process evidence), 8 (English documents and SRS 1.2), 9 (this report) and 10 (workflow rules) were open at the time of writing.

Peer review was planned, but GitHub contains no evidence that it took place. `docs/pr-review-records.md` states otherwise (section 7.7). **[TEAM TO COMPLETE: once reviews exist, list the pull request, reviewer and main finding.]**

### 7.5 Significant defects

| Defect | Class | How it was found | Root cause | Correction and evidence |
|---|---|---|---|---|
| Any user could mark as read or delete another user's notification | Authorization | Inspection while updating SRS 0.3 | The lookup used only the notification ID | Lookup by ID and recipient (`eba8bbb`); regression tests with a second user |
| Reopened requests disappeared from the board | Logic | Inspection while preparing SRS 1.0 | The board had no column for REOPENED | Fifth column added (`eba8bbb`); regression test |
| Signing out failed and the session stayed open | Integration | Week 5 interface review | The menu used a GET link although CSRF protection requires POST | Sign-out is now a form (`e676bbd`); accessibility and browser tests |
| Unknown pages redirected to the dashboard | Logic | Failed CI run 39 | A general handler caught the "not found" case | Separate 404 handler (`fd59d4b`); an existing test detected it |
| Any technician could process any request; any employee could close or reopen another person's request | Authorization | Review against the course topic | The rule checked the role, not the relation to the request | Checks for requester and assigned technician (`a25fb45`, PR 10) |
| Any signed-in user could read another person's request | Authorization | Review against the course topic | The page required only a signed-in user | Visibility check (`6f49109`, PR 10) |
| Anyone could register as a manager, with a password of any length | Authorization | Review against the course topic | The server trusted the submitted role; length was checked only in the browser | Fixed role and server check (`5890bf7`, PR 10) |
| CI stayed red for four runs | Test configuration | Failed CI runs 25 to 28 | New tests depended on a missing account, and work continued on a red `main` | Test account setup (`2e1415d`) |

### 7.6 Improvements

| Before | Change | After |
|---|---|---|
| CI ran only the tests. The first Dockerfile could not be built from a clean clone, and nobody noticed for 15 days | The Dockerfile was fixed on 11 December (`65509c6`) and an image build was added to CI on 17 December (`988c962`) | 17 of the next 22 CI runs built the image. The other five skipped it because the tests had failed |
| No automatic check for secrets, vulnerable libraries or unsafe Docker settings | Gitleaks, CodeQL and Trivy were added (`ad38aa4`, on `main` since 23 December) | 18 scan runs by 28 December, of which 16 completed and two were cancelled by newer pushes. The 21 critical library findings became visible |

Two further measures, WIP limits and real reviews, are proposed but have no result yet. **[TEAM TO COMPLETE: results after the limits and reviews are in use. No team improvement meeting is recorded; add only meetings that take place.]**

The main lessons are that tests and tools do not replace a visible process, that a board is useful only if it is updated when the work happens, and that role checks alone are not enough without ownership checks.

### 7.7 Records that do not agree

Three documents were added to `main` on 29 December (`cf15c6e`). They differ from GitHub and Jira. This report uses the GitHub and Jira records.

| Document | What it states | What GitHub, Jira or the code show |
|---|---|---|
| `docs/pr-review-records.md` | 22 pull requests, all merged after a review by another member | 10 pull requests, five of them merged, none with a review. The numbers and titles also differ: pull request 1, for example, is the profile page |
| `docs/kanban-metrics.md` | 58 completed cards, an active WIP limit of three, at least 95% compliance | 29 cards on the board on 28 December, no WIP limit configured, five cards in progress together from 23 to 25 December |
| `docs/customer-feedback.md` | Ten comments from two demos, nine of them resolved | No names, exact dates or forms. A date filter is listed as added, but no page offers one; the code has only a query that nothing uses |

**[TEAM TO CONFIRM: for each document, add the original evidence, or correct or remove it before submission.]**

## 8. Plan deviations and requirement changes

### 8.1 Deviations from the plan

| Plan | Outcome | Effect |
|---|---|---|
| Short-lived branches and reviewed pull requests | 43 of 57 commits went directly to `main`; no reviews on GitHub | Errors reached `main`, including all twelve failed CI runs |
| Board with six columns and WIP limits | Four columns, no limits | Overload and waiting time were not visible |
| Pagination and caching (KAN-24) | Pagination delivered, caching not | No measured need, but the card was closed although part of it is missing |
| Search and filtering | The query exists, but no page uses it | Users can only browse paginated lists |
| E-mail deferred by the course guide | Delivered as an optional extension, off by default | More code to maintain; not needed for the core workflow |
| Work tracked in Jira | Flyway, deployment scripts, security scans and monitoring have no cards | The board understates the work done |
| Week 6 from 30 December to 5 January | Most Week 6 work was committed on 28 December | Time remains for review and the missing evidence |

### 8.2 Requirement changes

The full record is in `docs/process/change-log.md` (pull request 7). It was reconstructed on 28 December from the SRS, the Jira cards and the Git history, because no log was kept during the project. For the implemented changes, no requester or approver is recorded.

| ID | Change | Affected | Status |
|---|---|---|---|
| CR-01 | Priority rises when the SLA is at risk or breached. This is the change challenge for Topic 4 | FR-50 to FR-56, FR-93 | Implemented on 9 December (`b84ca3b`) |
| CR-02 | Users can switch e-mail notifications off without deleting their address | FR-110, FR-121, FR-123 | Implemented on 16 December (`1054c3f`) |
| CR-03 | Only the recipient can mark or delete a notification | FR-94 | Implemented on 28 December (`eba8bbb`) |

CR-03 changes a rule that was already implemented:

| Step | Evidence |
|---|---|
| Original criterion | A signed-in user can mark a notification as read or delete it. The code found it by its number only |
| Revised criterion | The operation succeeds only for the recipient. A foreign number and a missing number give the same error, and nothing changes |
| Failing tests | The Week 6 report records two failures: reading and deleting another user's notification |
| Tests changed on purpose | `NotificationServiceTest` was updated to pass the recipient, because the old call without an owner is no longer allowed |
| Regression result | 187 of 187 tests passed at `eba8bbb`; CI run 41 passed |

**[TEAM TO COMPLETE: requester, approver and date for each change, and the client's view.]**

### 8.3 Rule changes in pull request 10

A review of the product on 28 December found gaps in the rules required for this topic. Ruhi Ensar Baştopçu asked for them to be closed. The changes are implemented in pull request 10. On 29 December, Mehmet Usta's commit `99f703e` added first versions of three of them to `main`: the resolution note, a limit of three reopenings, and no registration as MANAGER. Pull request 10 now contains both, with the limit from `main`. No approval of the combined rules is recorded.

| ID | Card | Before (`eba8bbb`) | Now |
|---|---|---|---|
| CR-04 | KAN-33 | Reopening was not limited | At most three reopenings, for every role |
| CR-05 | KAN-34 | A request could be resolved without a note | A note is required; reopening asks for a new one |
| CR-06 | KAN-35 | Status changes depended only on the role | The assigned technician or a manager starts and resolves; the requester or a manager closes and reopens |
| CR-07 | KAN-36 | Any signed-in user could open any request | An employee sees only their own requests |
| CR-08 | KAN-37 | The role was chosen at registration; password length was checked only in the browser | Always EMPLOYEE, at least eight characters; a manager gives roles later |
| CR-09 | KAN-38 | Only resolution had a deadline | Each priority also has a first-response deadline |

**Tests changed on purpose.** Seven existing test classes were adapted because the old calls no longer describe allowed behaviour: for example, tests now assign the technician, add a note before resolving, and register without a role. One more class also checks the new user page. The full suite then passed (section 5.1).

**Effect on existing data.** The number of earlier reopenings is taken from the audit log. A request without an assigned technician can no longer be started by a technician; a manager must assign it first.

## 9. Known limitations

The list describes revision `003d3ce`. Until pull request 10 is merged, `main` also has these gaps: its tests do not compile, any signed-in user can open any request, status changes depend only on the role, a new user can register as TECHNICIAN, password length is not checked on the server, and there is no first-response deadline. The first two points should be closed before any real use.

| # | Limitation | Practical effect |
|---:|---|---|
| 1 | The rate limit does not count login attempts, and a changed `X-Forwarded-For` header avoids it (KAN-49) | It does not slow down password guessing |
| 2 | Trivy reported 21 critical vulnerabilities in the Java libraries of Spring Boot 3.2.1 on 28 December (KAN-48) | The dependencies must be upgraded before production use; the scan reports them but does not stop the pipeline |
| 3 | Escalation changes the priority but not the stored deadline, while the SLA status uses the new, shorter duration | A request can appear as BREACHED before its displayed deadline |
| 4 | A missed first response is shown only on the request page | Nobody is notified, and the reports do not count it |
| 5 | Role changes are written only to the application log, without the manager who made them; SLA breaches are not in the audit log | The audit history of these events is incomplete |
| 6 | Requests have no version check | If two people change the same request at the same moment, the last save wins |
| 7 | Cycle time in the product reports starts at creation, not at the start of work | The value includes waiting time and is higher than the usual Kanban measure |
| 8 | Caching is not implemented (KAN-39), and the filter query is not connected to a page | No measured need for caching at the tested size; users can only browse the lists |
| 9 | The reopening limit and the response times were not confirmed by a client | They may need to change after a real review |
| 10 | The interface is in Turkish, with a few new error messages in English | Users who do not read Turkish cannot use it without help, and the language is mixed |

Not tested: simultaneous changes to the same request, load with many users, PostgreSQL performance and real e-mail delivery. The browser tests were not run again after pull request 10.

## 10. Team contributions

This section lists only work that can be linked to a commit or pull request. Commit counts are given for traceability and are not a measure of performance. They include merge commits and add up to 57. The commits of pull request 10 are not on `main` and are not counted for any member, because Claude wrote them.

| Member | Commits on `main` | Main evidence |
|---|---:|---|
| Mehmet Usta | 18 | Project setup, domain model, state machine and SLA (`ae61bb1`); services, controllers, security and pages (`23f1b4c`); audit log, reports and escalation (`b84ca3b`); in-app notifications and comments (`dfda6c0`); pagination, XSS and rate limit filters (`1062f17`); error handling and Week 6 fixes (`e4c1fdf`, `fd59d4b`); resolution note, reopening limit and registration check with tests (`da979ec`, `99f703e`); English SRS 1.1 (`3a83235`); process documents (`cf15c6e`) |
| Ruhi Ensar Baştopçu | 22 | Docker build and Compose (`65509c6`); SRS; deployment guide; Flyway (`daa5f2d`, PR 2); CI improvements (`988c962`); deployment scripts (`b13a1f0`); security scans (`ad38aa4`); OpenAPI (`557c36b`); monitoring (`f490c46`) |
| Burakhan Gültoplar | 7 | Profile page and 16 tests (`1054c3f`, `9fbcf59`, PR 1); shared accessible layout, working sign-out and role-based lists (`e676bbd`); Playwright and accessibility tests and report (`6b90b44`, `baeb82e`, PR 3); Week 6 interface polish and user guide (PR 6, open) |
| Utku Yüksel | 10 | Report calculation fix and audit integration test (`970dce0`, `85bac39`); SLA notifications (`7b65e61`); e-mail notifications and preferences (`30ab71a`, `5da89c5`); workflow and performance tests (`82856ff`); notification ownership, reopened column and regression report (`eba8bbb`) |

| Point | Status |
|---|---|
| Burakhan Gültoplar, Weeks 1 to 3 | **[TEAM TO CONFIRM: no commit before 16 December, and the member's contribution file leaves these weeks open. Describe the work or state that there was none]** |
| Ruhi Ensar Baştopçu and Utku Yüksel, Weeks 1 and 2 | **[TEAM TO CONFIRM: both contribution files mark the items as done, but the first commits are dated 11 and 10 December]** |
| Assignees of the Week 1 to 3 cards | **[TEAM TO CONFIRM: assignees were set on 14 December, after the work. Several cards name members other than the author of the first commit]** |
| Authors of the five TDD cycles on `main` | **[TEAM TO CONFIRM: the commit message names all four members, but both commits come from Mehmet Usta's account]** |
| Work done in pairs or together | **[TEAM TO COMPLETE: participants, work item and date]** |
| Requirements, implementation, test and review contribution of each member | **[TEAM TO COMPLETE: reviews are missing for every member]** |

## 11. Use of AI assistance

The course guide requires the purpose and the adopted outputs to be recorded. The repository shows the following:

- Eleven commits on `main` name Claude as co-author.
- Pull requests 2, 4 and 5 state that they were made with Claude Code.
- The open pull requests 6 to 10 also state that they were made with Claude Code. Claude wrote the rules and tests of pull request 10 at the request of Ruhi Ensar Baştopçu.
- The Week 6 regression report states that ChatGPT helped to find the two defects, draft the tests, implement the fixes and write the report.
- Claude was used to check this report against the code and to rewrite it in English.

Co-author lines are not a complete record, because AI assistance can be used without adding one.

| Member | Purpose and adopted output | How it was verified, and corrections |
|---|---|---|
| Mehmet Usta | **[TEAM TO COMPLETE]** | **[TEAM TO COMPLETE]** |
| Ruhi Ensar Baştopçu | **[TEAM TO COMPLETE]** | **[TEAM TO COMPLETE]** |
| Burakhan Gültoplar | **[TEAM TO COMPLETE]** | **[TEAM TO COMPLETE]** |
| Utku Yüksel | **[TEAM TO COMPLETE]** | **[TEAM TO COMPLETE]** |

## 12. Conclusion

The team delivered a working request workflow: an employee can open a request, a manager can assign it, a technician can resolve it, and the requester can close or reopen it. With pull request 10, the rules for permissions, resolution, reopening and response deadlines are enforced on the server. SLA tracking, escalation, notifications, an audit log and manager reports support this workflow. All 240 automated tests pass at that revision, and line coverage is above the course target.

The product is suitable for a demonstration with synthetic data. It is not ready for real use until login attempts are limited and the vulnerable libraries are upgraded (section 9). The process evidence is weaker than the product: reviews, client feedback and TDD cycles by the members are not recorded reliably (sections 5.4 and 7.7).

## Appendix A. Evidence locations

| Evidence | Location |
|---|---|
| Repository | <https://github.com/mehmetusta03/it-helpdesk> |
| Jira board | <https://mehmetustasb.atlassian.net>, project KAN |
| CI and security scan history | <https://github.com/mehmetusta03/it-helpdesk/actions> |
| Requirements and traceability | `docs/SRS.md` |
| UML source files | `docs/diagrams/` |
| Deployment, backup and rollback | `docs/deployment.md` |
| Week 5 interface and accessibility report | `docs/week5-ui-accessibility-report.md` |
| Week 6 regression report | `docs/week6-regression-report.md` |
| Contribution files | `docs/contributors/` |
| Evidence index, Kanban policy, flow measures, change log | `docs/process/` (pull request 7, open) |
| Client feedback | `docs/customer-feedback.md` **[TEAM TO CONFIRM: see section 7.7]** |
