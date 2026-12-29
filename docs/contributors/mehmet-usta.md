# Contributor: Mehmet Usta

| Field | Details |
|------|-------|
| **Full name** | Mehmet Usta |
| **Student ID** | 220315026 |
| **GitHub** | @mehmetusta03 |
| **Jira** | mehmetustasb (mehmetustasb.atlassian.net) |
| **Role** | Project Lead / Full-Stack Developer |

## Areas of Responsibility

- Project architecture and Spring Boot configuration
- Backend development (Service layer, Repository, Security)
- CI/CD pipeline (GitHub Actions, Docker)
- Jira board management and sprint tracking
- Code review and merging

## Weekly Contributions

### Week 1 (25 Nov - 1 December)
- [x] Creating the project scaffold (Spring Boot 3.2.1, Java 17)
- [x] Domain models: ServiceRequest, User, enums
- [x] State machine pattern implementation
- [x] SLA service and deadline calculation
- [x] Repository layer and TDD tests
- [x] CI pipeline (GitHub Actions) + Docker configuration
- **Commit:** e96ec2b - Initial project scaffold

### Week 2 (2 - 8 December)
- [x] ServiceRequestService (business logic layer)
- [x] Controller layer (CRUD operations)
- [x] Thymeleaf UI - Kanban board view
- [x] Spring Security (BCrypt, role-based auth)
- [x] 43 unit tests (TDD approach)
- **Commit:** dec1d57 - Week 2: Service layer, controllers, Kanban UI and tests

### Week 3 (9 - 15 December)
- [x] AuditLog model and service
- [x] ReportingService (Kanban flow metrics)
- [x] EscalationService (priority escalation - Change Challenge)
- [x] Manager reporting dashboard
- [x] Audit log viewing page
- [x] 25 new tests (68 in total)
- **Commit:** (today)

### Week 4 (16 - 22 December)
- [x] **KAN-20** — In-app notification system (NotificationType, Notification entity, NotificationService, NotificationController, notifications.html)
- [x] **KAN-22** — Comment/note system (Comment entity, CommentService, internal note support, role-based visibility)
- [x] Notification integration: status change and assignment notifications added to ServiceRequestService
- [x] Notification badge added to the dashboard
- [x] 25 new tests (12 notification + 13 comment) — 95 in total
- [x] Comprehensive UML diagrams: Use Case, Class, ER, Sequence, State Machine, Architecture, Deployment
- [x] SRS v0.2 update (notifications FR-90–96, comments FR-100–105)
- **Commit:** 0138bf8, bb1f07c

### Week 5 (23 - 29 December)
- [x] **Pagination implementation** — Spring Data `Pageable` support added to the Repository, Service and Controller layers
  - ServiceRequestRepository: `findAllByOrderByCreatedAtDesc`, `findByRequesterOrderByCreatedAtDesc`, `findByAssignedTechnicianOrderByCreatedAtDesc`, `findByFilters` (paginated)
  - NotificationRepository: `findByRecipientOrderByCreatedAtDesc` (paginated)
  - AuditLogRepository: `findAllByOrderByPerformedAtDesc`, `findByEntityTypeAndEntityIdOrderByPerformedAtDesc` (paginated)
  - Paginated methods added to the Service layer
  - `page`/`size` parameters added to DashboardController and NotificationController
- [x] **Security hardening**
  - `RateLimitFilter` — limit of 100 requests per minute per IP (based on ConcurrentHashMap)
  - `XssFilter` — removes `<script>` tags, event handlers and the `javascript:` protocol from request parameters
  - `SecurityConfig` updated: X-XSS-Protection, X-Content-Type-Options, X-Frame-Options (SAMEORIGIN), HSTS, session management (max 3 sessions), CSRF protection active
- [x] **Integration tests** — 4 new test classes
  - `SecurityIntegrationTest` — Auth, CSRF, security headers, role-based access (7 tests)
  - `DashboardPaginationTest` — Pagination tests (5 tests)
  - `XssFilterTest` — XSS protection tests (3 tests)
  - `RateLimitFilterTest` — Rate limit tests (2 tests)
- **Commit:** (Week 5)

### Week 6 (30 December - 5 January)
- [x] **Final bug fixes**
  - `GlobalExceptionHandler` — catches all errors with `@ControllerAdvice`; Turkish error messages for the user, stack trace leakage prevented
  - `RateLimitFilter` memory leak fixed — old IP buckets are cleaned up periodically (`evictStaleBuckets`)
  - `ServiceRequestController.createRequest` — empty description validation added
  - `ServiceRequestController.addResolutionNotes` — EMPLOYEE role blocked (authorization check)
  - `DashboardController` — page size limit (max 50), protection against negative page numbers
- [x] **Presentation preparation** — Presentation outline and time plan (docs/presentation-outline.md)
- [x] **Bug fix tests** — `BugFixIntegrationTest` (6 tests): empty description, authorization check, pagination limits
- **Commit:** (today)

## Commit Schedule

| Day | Planned work |
|-----|-------------|
| Monday | New feature development + tests |
| Wednesday | Bug fix, refactoring, code review |
| Friday | Integration, documentation, sprint review |
| Sunday (optional) | Weekly summary, Jira board update |
