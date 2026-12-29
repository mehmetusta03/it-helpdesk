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
