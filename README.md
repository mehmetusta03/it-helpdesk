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
