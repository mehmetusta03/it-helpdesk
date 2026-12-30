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

- **Backend:** Java 17, Spring Boot 3.5.16
- **Frontend:** Thymeleaf (server-side rendered)
- **Database:** PostgreSQL 16 (production), H2 (tests)
- **Build:** Maven, JaCoCo code coverage
- **CI:** GitHub Actions
- **Deploy:** Docker + Docker Compose

## Quick Start

You need Docker with Compose. Nothing else has to be installed.

```bash
git clone https://github.com/mehmetusta03/it-helpdesk.git
cd it-helpdesk
docker compose up --build
```

Open `http://localhost:8080` when the log shows `Started ItHelpdeskApplication`. Stop with `Ctrl+C`; the data stays in a Docker volume.
To start with an empty database, run `docker compose down -v` first. This deletes all data.

### Demo accounts

The development setup creates these accounts, all with the password `password123`:

| Username | Role | Can do |
|---|---|---|
| `ahmet.yilmaz` | Employee | Create requests, comment, close or reopen own requests |
| `elif.demir`, `can.ozturk` | Technician | Work on assigned requests, write internal notes |
| `zeynep.kaya` | Manager | Assign technicians, change priorities and roles, see reports and the audit log |

Everyone who registers becomes an employee. A manager gives other roles on the **Kullanıcılar** (Users) page.
The user interface is in Turkish. The [user guide](docs/user-guide.md) explains every page in English.

### Tests

```bash
mvn clean verify    # Java 17 and Maven; uses an in-memory database
```

CI also starts the application with Docker Compose and runs a request lifecycle and browser tests against it.

## Key Features

- Request lifecycle: OPEN → IN_PROGRESS → RESOLVED → CLOSED, or REOPENED (three times by the requester, then only by a manager)
- SLA deadlines by priority: Critical 4 h, High 8 h, Medium 24 h, Low 72 h
- Automatic escalation, and manual priority changes with a choice about the deadline
- Rules for who may see and change a request
- Kanban board, reports, audit log, comments and internal notes
- Notifications in the application and, if enabled, by email

## Configuration

All settings are environment variables. Copy `.env.example` to `.env` and change what you need.
[docs/deployment.md](docs/deployment.md) describes every variable, the production setup, backups and monitoring.

**API documentation:** sign in, then open `http://localhost:8080/swagger-ui.html`. Details: [docs/api.md](docs/api.md).

**Email** is off by default. To turn it on:

1. Set `SPRING_MAIL_HOST`, `SPRING_MAIL_PORT`, `SPRING_MAIL_USERNAME` and `SPRING_MAIL_PASSWORD` for your SMTP server.
   Port 587, authentication and STARTTLS are the defaults.
2. Set `HELPDESK_MAIL_FROM` to an allowed sender address and `HELPDESK_MAIL_ENABLED=true`, then restart.
3. Save your address on the **Bildirimler** (Notifications) page. Clear the field to stop the emails.

Emails contain only the type of event and the request number. If sending fails, the notification in the application remains.

## Project Method

- **Kanban** on a Jira board, with a limit of 3 cards in progress and 2 in review since 30 December 2026
- **Pull requests** with one approval and green checks since 30 December 2026; earlier work was merged without review
- **Test-driven development** for the rules listed in [docs/tdd-cycles.md](docs/tdd-cycles.md)

[docs/evidence-index.md](docs/evidence-index.md) links to all documents and lists what is still missing.

## Use of AI Tools

AI tools wrote a large part of the code, the tests and the documents.

| Tool | Used for |
|---|---|
| Claude (Anthropic) | Code, tests, database migrations, CI configuration, documents, analysis of errors, and preparing reviews |
| ChatGPT (OpenAI) | A technical review of pull request 19 |

- Pull requests from 14 on say in their description how AI was used. Most earlier commits do not record it.
- The team decided the rules, tested changes in the browser and approved the pull requests. `docs/tdd-cycles.md` shows for each cycle what came from a person and what from a tool.
- AI output was not always right. On 29 December five pull requests were merged with wrong conflict resolutions and broke `main` (DEF-07 in the [defect log](docs/defect-log.md)). Some documents contained statements without evidence, such as interviews that were not recorded; they were corrected on 29 and 30 December.
