# IT Help Desk — Project Presentation Outline

## 1. Project Introduction (2 min)
- **Project Name:** IT Help Desk and Service Request Workflow
- **Methodology:** Kanban (WIP limits, flow metrics, continuous delivery)
- **Technology Stack:** Java 17, Spring Boot 3.5.16, PostgreSQL 16, Thymeleaf, Docker
- **Team:** Mehmet Usta (Project Leader), Burakhan Gültoplar (Frontend), Utku Yüksel (Test), Ruhi Ensar Baştopçu (DevOps)

## 2. Architecture Overview (3 min)
- Layered architecture: Controller → Service → Repository → PostgreSQL
- Role-based authorization with Spring Security (EMPLOYEE, TECHNICIAN, MANAGER)
- Request lifecycle via state machine pattern (OPEN → IN_PROGRESS → RESOLVED → CLOSED/REOPENED)
- SLA service: Automatic deadline calculation by priority (CRITICAL: 4h, HIGH: 8h, MEDIUM: 24h, LOW: 72h)
- Diagrams: Use Case, Class, ER, Sequence, State Machine, Architecture, Deployment

## 3. Features and Demo (5 min)
### Core Features
- Request creation, status changes, technician assignment
- Kanban board view (request distribution by column)
- Notification system (in-app + optional email)
- Comment and internal note system (role-based visibility)
- User profile and password change

### Advanced Features
- SLA tracking and automatic escalation (Change Challenge)
- Manager reporting dashboard (KPI cards, flow metrics)
- Audit log — traceability of all operations
- Pagination on all lists
- Security: XSS filter, rate limiter, CSRF, security headers
- API documentation (Swagger/OpenAPI)
- Monitoring (Prometheus + Grafana)

## 4. Quality Assurance (2 min)
- **TDD approach:** Red-Green-Refactor cycle
- **Test count:** 170+ unit and integration tests
- **Code coverage:** JaCoCo — line 93%, branch 81%
- **CI/CD:** GitHub Actions — automatic build + test on every push
- **Security scanning:** Automated dependency and code security analysis
- **Performance testing:** Pagination verification with 1,000 records (<500ms p95)

## 5. Kanban Metrics (2 min)
- Jira board: 6-week sprint tracking
- Weekly commit distribution (2-3 days per team member)
- WIP limits and flow efficiency
- Sprint report results

## 6. Deployment (1 min)
- Single-command setup with Docker Compose
- Production overlay (docker-compose.prod.yml)
- Database migration with Flyway
- Configuration via environment variables

## 7. Lessons Learned and Conclusion (1 min)
- Advantages of continuous delivery with Kanban
- Benefits of the state machine pattern for managing complex workflows
- Impact of TDD on producing quality code
- Teamwork and task distribution experience

---

## Presentation Notes

| Slide | Content | Duration |
|-------|---------|----------|
| 1 | Cover: Project name, team, date | — |
| 2-3 | Project introduction and technology stack | 2 min |
| 4-5 | Architecture diagrams (Architecture + Deployment) | 3 min |
| 6-9 | Live demo / screenshots | 5 min |
| 10-11 | Test and CI/CD results | 2 min |
| 12 | Jira Kanban metrics | 2 min |
| 13 | Deployment | 1 min |
| 14 | Conclusion and questions | 1 min |

**Total:** ~16 minutes (excluding Q&A)
