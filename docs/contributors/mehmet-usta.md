# Contributor: Mehmet Usta

| Field | Information |
|-------|-------------|
| **Full Name** | Mehmet Usta |
| **Student ID** | 220315026 |
| **GitHub** | @mehmetusta03 |
| **Jira** | mehmetustasb (mehmetustasb.atlassian.net) |
| **Role** | Project Leader / Full-Stack Developer |

## Areas of Responsibility

- Project architecture and Spring Boot configuration
- Backend development (Service layer, Repository, Security)
- CI/CD pipeline (GitHub Actions, Docker)
- Jira board management and sprint tracking
- Code review and merge operations

## Weekly Contributions

### Week 1 (25 Nov – 1 Dec)
- [x] Created project scaffold (Spring Boot 3.2.1, Java 17)
- [x] Domain models: ServiceRequest, User, enums
- [x] State machine pattern implementation
- [x] SLA service and deadline calculation
- [x] Repository layer and TDD tests
- [x] CI pipeline (GitHub Actions) + Docker configuration
- **Commit:** e96ec2b — Initial project scaffold

### Week 2 (2 – 8 Dec)
- [x] ServiceRequestService (business logic layer)
- [x] Controller layer (CRUD operations)
- [x] Thymeleaf UI — Kanban board view
- [x] Spring Security (BCrypt, role-based auth)
- [x] 43 unit tests (TDD approach)
- **Commit:** dec1d57 — Week 2: Service layer, controllers, Kanban UI and tests

### Week 3 (9 – 15 Dec)
- [x] AuditLog model and service
- [x] ReportingService (Kanban flow metrics)
- [x] EscalationService (priority escalation — Change Challenge)
- [x] Manager reporting dashboard
- [x] Audit log viewing page
- [x] 25 new tests (total 68)

### Week 4 (16 – 22 Dec)
- [x] **KAN-20** — In-app notification system (NotificationType, Notification entity, NotificationService, NotificationController, notifications.html)
- [x] **KAN-22** — Comment/note system (Comment entity, CommentService, internal note support, role-based visibility)
- [x] Notification integration: Added status change and assignment notifications to ServiceRequestService
- [x] Added notification badge to dashboard
- [x] 25 new tests (12 notification + 13 comment) — total 95
- [x] Comprehensive UML diagrams: Use Case, Class, ER, Sequence, State Machine, Architecture, Deployment
- [x] SRS v0.2 update (notification FR-90–96, comment FR-100–105)
- **Commits:** 0138bf8, bb1f07c

### Week 5 (23 – 29 Dec)
- [x] **Pagination implementation** — Added Spring Data `Pageable` support to Repository, Service, and Controller layers
  - ServiceRequestRepository: `findAllByOrderByCreatedAtDesc`, `findByRequesterOrderByCreatedAtDesc`, `findByAssignedTechnicianOrderByCreatedAtDesc`, `findByFilters` (paginated)
  - NotificationRepository: `findByRecipientOrderByCreatedAtDesc` (paginated)
  - AuditLogRepository: `findAllByOrderByPerformedAtDesc`, `findByEntityTypeAndEntityIdOrderByPerformedAtDesc` (paginated)
  - Added paginated methods in service layer
  - Added `page`/`size` parameters to DashboardController and NotificationController
- [x] **Security hardening**
  - `RateLimitFilter` — 100 requests per minute per IP (ConcurrentHashMap-based)
  - `XssFilter` — Sanitizes `<script>` tags, event handlers, and `javascript:` protocol from request parameters
  - Updated `SecurityConfig`: X-XSS-Protection, X-Content-Type-Options, X-Frame-Options (SAMEORIGIN), HSTS, session management (max 3 sessions), CSRF protection enabled
- [x] **Integration tests** — 4 new test classes
  - `SecurityIntegrationTest` — Auth, CSRF, security headers, role-based access (7 tests)
  - `DashboardPaginationTest` — Pagination tests (5 tests)
  - `XssFilterTest` — XSS protection tests (3 tests)
  - `RateLimitFilterTest` — Rate limit tests (2 tests)

### Week 6 (30 Dec – 5 Jan)
- [x] **KAN-35, KAN-36, KAN-37** — access rules, registration and roles (PRs #14, #16)
- [x] **KAN-46** — TDD cycle: priority change and deadline (PR #19)
- [x] **KAN-48, KAN-49** — dependency upgrade, sign-in limit (PRs #17, #21)
- [x] Smoke and browser tests in CI (PR #15); DEF-05 and DEF-06 found and fixed (PR #20)
- [x] WIP limits on the board (KAN-43) and protection of `main` (KAN-44)
- [x] Client session (KAN-45); tested and approved PRs #23 and #25
- [x] **Final bug fixes**
  - `GlobalExceptionHandler` — `@ControllerAdvice` catches all errors; user-friendly error messages, prevented stack trace leakage
  - `RateLimitFilter` memory leak fix — Stale IP buckets cleaned periodically (`evictStaleBuckets`)
  - `ServiceRequestController.createRequest` — Added empty description validation
  - `ServiceRequestController.addResolutionNotes` — Blocked EMPLOYEE role (authorization check)
  - `DashboardController` — Page size limit (max 50), negative page number protection
- [x] **Presentation preparation** — Presentation outline and time plan (docs/presentation-outline.md)
- [x] **Bug fix tests** — `BugFixIntegrationTest` (6 tests): empty description, authorization check, pagination limits

## Activity Breakdown

| Activity | Evidence |
|----------|----------|
| **Requirements** | SRS authoring (v1.0 → v1.2), user requirements, acceptance criteria, decision table |
| **Testing** | 95+ tests, TDD cycles 1 & 5, integration tests, regression report |
| **Implementation** | Core backend (models, services, controllers, security, pagination) |
| **Review** | PR reviews (see docs/pr-review-records.md) |

### Estimated Hours

> Calculated from Git on 30 December 2026, not from a time record: about 41 hours. 69 commits form 16 work sessions (a new one after a break of 90 minutes). The time between commits in a session is 9 hours; up to 2 hours before the first commit of each session are added as an assumption. The time includes work done by AI tools.

| Activity | Hours (approx.) | Percentage |
|----------|---------------:|----------:|
| Requirements & Design, documents | 18 | 44% |
| Implementation, CI | 11 | 27% |
| Testing | 10 | 24% |
| Code Review | 2 | 5% |

Two hours are assumed for the tests and reviews of PRs #23 and #25. The other hours are divided by the number of commits of each kind.

## Commit Schedule

| Day | Planned Work |
|-----|-------------|
| Monday | New feature development + tests |
| Wednesday | Bug fix, refactoring, code review |
| Friday | Integration, documentation, sprint review |
| Sunday (optional) | Weekly summary, Jira board update |
