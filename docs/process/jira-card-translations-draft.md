# Draft: English Text for Cards KAN-4 to KAN-32

**Status: draft. Nothing here has been written to Jira.** After the team approves it (KAN-51), only the title and the description are changed. Status, dates, assignee, labels and history stay as they are.

This is a translation of what the cards say, not a claim that all of it was delivered. The cards had no acceptance criteria, and none are added now, because criteria written afterwards would look like original ones.

| Card | Current title | English title | English description | Checked by |
|---|---|---|---|---|
| KAN-4 | Proje scaffold ve Spring Boot yapılandırması | Project scaffold and Spring Boot configuration | Spring Boot 3.2.1, Java 17, Maven, project directory structure, application.yml, Docker + docker-compose.yml | |
| KAN-5 | Domain modelleri (ServiceRequest User enums) | Domain models (ServiceRequest, User, enums) | ServiceRequest entity, User entity, RequestStatus/Priority/RequestCategory/Role/SlaStatus enums | |
| KAN-6 | State machine pattern implementasyonu | State machine pattern implementation | RequestStatus transition rules (OPEN→IN_PROGRESS→RESOLVED→CLOSED/REOPENED), role-based authorization | |
| KAN-7 | SLA servisi ve deadline hesaplama | SLA service and deadline calculation | SlaService: deadline calculation (CRITICAL 4h, HIGH 8h, MEDIUM 24h, LOW 72h) and SLA status check | |
| KAN-8 | Repository katmanı ve TDD testleri | Repository layer and TDD tests | ServiceRequestRepository, UserRepository, JPA queries, first unit tests | |
| KAN-9 | CI/CD pipeline (GitHub Actions + Docker) | CI/CD pipeline (GitHub Actions + Docker) | GitHub Actions CI workflow, Dockerfile, docker-compose.yml, H2 test profile | |
| KAN-10 | Service layer (iş mantığı katmanı) | Service layer (business logic) | ServiceRequestService: createRequest, changeStatus, assignTechnician, addResolutionNotes, role-based validation | |
| KAN-11 | Controller katmanı (CRUD) | Controller layer (CRUD) | ServiceRequestController: form, detail, status change, assign and resolve endpoints | |
| KAN-12 | Thymeleaf Kanban board UI | Thymeleaf Kanban board UI | dashboard.html Kanban board view, request-form.html, request-detail.html, style.css | |
| KAN-13 | Spring Security (auth ve role-based) | Spring Security (authentication and role-based access) | SecurityConfig, BCrypt password hashing, EMPLOYEE/TECHNICIAN/MANAGER roles, login page | |
| KAN-14 | Hafta 1-2 birim testleri (43 test) | Unit tests for weeks 1 and 2 (43 tests) | ServiceRequestServiceTest, SlaServiceTest, UserServiceTest: 43 unit tests in total | |
| KAN-15 | AuditLog modeli ve servisi | AuditLog model and service | AuditLog entity, AuditAction enum, AuditLogRepository, AuditLogService: a record of every status change | |
| KAN-16 | ReportingService (Kanban flow metrikleri) | ReportingService (Kanban flow metrics) | Calculation of cycle time, lead time, throughput, WIP, work item age, SLA compliance rate and technician workload | |
| KAN-17 | EscalationService (Change Challenge) | EscalationService (Change Challenge) | Automatic priority escalation: AT_RISK + no technician → escalate, BREACHED → escalate, requests that need the manager's attention | |
| KAN-18 | Manager raporlama dashboard'u | Manager reporting dashboard | ReportController, reports.html KPI cards, distributions by status/priority/category, audit-log.html viewer | |
| KAN-19 | Hafta 3 testleri (25 yeni test) | Week 3 tests (25 new tests) | ReportingServiceTest (10), EscalationServiceTest (11), AuditLogServiceTest (4): 68 tests in total | |
| KAN-20 | In-app bildirim sistemi | In-app notification system | User notifications: when a new request is assigned, when a status changes, SLA warning, in-app notification panel | |
| KAN-21 | E-posta bildirim entegrasyonu | Email notification integration | Spring Mail integration, email templates, management of notification preferences | |
| KAN-22 | Yorum/not sistemi | Comment and note system | Adding comments to the request detail page, internal notes (technician/manager only), comment history | |
| KAN-23 | Kullanıcı profil yönetimi | User profile management | Viewing and editing the profile, changing the password, notification preferences page | |
| KAN-24 | Pagination ve caching | Pagination and caching | Spring Data Pageable, request list pagination, Redis/Caffeine cache, query optimization | |
| KAN-25 | Güvenlik sıkılaştırma (CSRF XSS rate limiting) | Security hardening (CSRF, XSS, rate limiting) | CSRF token validation, XSS protection, rate limiting, input validation, security headers | |
| KAN-26 | Entegrasyon testleri | Integration tests | @SpringBootTest integration tests, controller tests (@WebMvcTest), repository tests (@DataJpaTest) | |
| KAN-27 | API dokümantasyonu (Swagger/OpenAPI) | API documentation (Swagger/OpenAPI) | SpringDoc OpenAPI integration, endpoint documentation, Swagger UI | |
| KAN-28 | Kod kapsama hedefi %80+ | Code coverage target of 80% or more | JaCoCo code coverage analysis, completing the missing test areas, coverage report | |
| KAN-29 | Final bug fix ve polish | Final bug fixes and polish | Last bug fixes, UI/UX improvements, performance check | |
| KAN-30 | Deployment rehberi | Deployment guide | Production deployment steps, environment variables, database migration, monitoring | |
| KAN-31 | Sunum hazırlığı | Presentation preparation | Demo scenario, presentation slides, Kanban metrics report, retrospective | |
| KAN-32 | SRS dokümantasyonu (final) | SRS documentation (final) | Final version of the Software Requirements Specification, use case diagrams, system architecture, test report | |

## Points to keep in mind

- **KAN-24:** The code has pagination but no caching. Keep "caching" in the text; KAN-39 covers the gap.
- **KAN-29:** Closed while CI was red. Do not reword it to hide this.
- **KAN-31:** The card asks for a Kanban metrics report and a retrospective. No retrospective is recorded, and the metrics were first written on 28 December.
