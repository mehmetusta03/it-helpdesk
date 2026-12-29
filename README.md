# IT Help Desk & Service Request Workflow

**Software Engineering Course — Fall 2026 Semester Project**
Manisa Celal Bayar University — Computer Engineering

## Team (Group 4 / Team 37)

| Name | Student ID |
|---|---|
| Burakhan Gültoplar | 220315020 |
| Mehmet Usta | 220315026 |
| Utku Yüksel | 220315027 |
| Ruhi Ensar Baştopçu | 220315055 |

## About

A web-based IT Help Desk system for managing service requests using the **Kanban** methodology. Employees submit requests, technicians handle them, and managers oversee the workflow with SLA tracking and role-based authorization.

## Tech Stack

- **Backend:** Java 17, Spring Boot 3.2.1
- **Frontend:** Thymeleaf (server-side rendered)
- **Database:** PostgreSQL 16 (production), H2 (tests)
- **Build:** Maven, JaCoCo code coverage
- **CI:** GitHub Actions
- **Deploy:** Docker + Docker Compose

## Quick Start

```bash
# Clone
git clone https://github.com/mehmetusta03/it-helpdesk.git
cd it-helpdesk

# Run with Docker
docker-compose up --build

# Or run locally (requires PostgreSQL)
mvn spring-boot:run
```

Application runs at `http://localhost:8080`

### Default Accounts

The application creates roles through registration:

| Role | How to access |
|------|--------------|
| Employee | Register at `/register` (default role) |
| Technician | Register at `/register` (default role) |
| Manager | Set `HELPDESK_ADMIN_USERNAME` and `HELPDESK_ADMIN_PASSWORD` in `.env`, a manager account is created on first startup |

Copy `.env.example` to `.env` and fill in the values before running.

## Project Methodology

- **Kanban** with WIP limits and flow metrics
- **TDD** (Red-Green-Refactor)
- 6-week iterative development cycle

## Key Features

- Service request lifecycle (OPEN → IN_PROGRESS → RESOLVED → CLOSED)
- SLA tracking with priority-based deadlines (Critical: 4h, High: 8h, Medium: 24h, Low: 72h)
- Role-based access control (Employee, Technician, Manager)
- Kanban board visualization
- Request categorization (Hardware, Software, Access, Network)

## API documentation (Swagger)

After signing in, all endpoints can be browsed at `http://localhost:8080/swagger-ui.html`.
Details: [docs/api.md](docs/api.md).

## Email notifications

Spring Mail is off by default. If you use Docker Compose, add the email settings from
`.env.example` to your `.env` file. When running with Maven, define the same variables
in the application's environment.

1. Set `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME` and
   `SPRING_MAIL_PASSWORD` for your SMTP server.
   Port 587, authentication and STARTTLS are used by default.
2. Change `HELPDESK_MAIL_FROM` to a permitted sender address.
   Set `HELPDESK_MAIL_ENABLED=true` and restart the application.
3. Save your own email address on the notifications page ("Bildirimler" in the interface).
   To stop delivery, clear the field and save.

The email contains the event type and, if there is one, the request number. Request descriptions
and comments stay in the application. Delivery is attempted after the database transaction
completes. If SMTP fails, the in-app notification is kept and there is no automatic retry.

The SLA status of active requests is checked once a minute by default.
The interval can be set in milliseconds with `helpdesk.sla.refresh-ms`.
At-risk and breach notifications are sent to the assigned technician when the request enters that state.

## Project Structure

```
it-helpdesk/
├── src/main/java/com/ithelpdesk/   # Application source code
│   ├── config/                      # Security, OpenAPI, Clock configs
│   ├── controller/                  # REST & MVC controllers
│   ├── model/                       # JPA entities (User, ServiceRequest, etc.)
│   ├── repository/                  # Spring Data JPA repositories
│   ├── service/                     # Business logic & SLA engine
│   └── web/                         # UI helpers (labels, formatters)
├── src/main/resources/templates/    # Thymeleaf HTML templates
├── src/test/java/                   # Unit & integration tests (JUnit 5, Mockito)
├── docs/                            # All project documentation
│   ├── diagrams/                    # UML & architecture diagrams (Mermaid)
│   ├── contributors/                # Individual contribution records
│   ├── process/                     # Kanban policy, flow metrics, templates
│   └── final-report/                # Semester final report
├── .github/workflows/               # CI pipeline (ci.yml) & security scan
├── docker-compose.yml               # PostgreSQL + App + Grafana stack
└── pom.xml                          # Maven build (Java 17, Spring Boot 3.2.1)
```

## AI Tool Disclosure

This project used **Claude** (Anthropic) as an AI coding assistant during development.
AI was used for: boilerplate code generation, test scaffolding, documentation drafting,
and CI pipeline configuration. All AI-generated code was reviewed, tested, and validated
by the team before merging. The TDD cycles document ([docs/tdd-cycles.md](docs/tdd-cycles.md))
explicitly notes which commits were AI-assisted.

## Documentation

All project documentation is in the `docs/` directory. The evidence index
([docs/evidence-index.md](docs/evidence-index.md)) links to every artifact.

## License

This project was developed as a university course assignment and is not licensed for commercial use.
