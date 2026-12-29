# Jira Kanban Board Setup Guide

## 1. Creating the Project

1. Open an account on the free [Jira](https://www.atlassian.com/software/jira/free) plan
2. **Create Project** → select a **Kanban** board
3. Project name: `IT Help Desk` | Key: `ITHD`
4. Invite the instructor: add the instructor's email address under **Project Settings → People → Add people** (Viewer role)

## 2. Defining the Workflow

Board Settings → Columns:

| Column | WIP limit | Description |
|-------|-----------|----------|
| Backlog | - | Planned work that has not started |
| Ready | 4 | Requirements and acceptance criteria defined, ready for development |
| In Progress | 3 | Active development + TDD (Red-Green-Refactor) |
| Code Review | 2 | PR opened, waiting for review |
| Testing | 2 | CI passed, being tested |
| Done | - | Completed and merged |

### WIP Limit Policy
- **WIP = 3** (In Progress): 4 people in the team, at most 3 items in parallel
- **WIP = 2** (Code Review): To prevent reviews from piling up
- **WIP = 2** (Testing): To prevent a testing bottleneck
- When a WIP limit is breached: finish existing work before pulling new work
- Pull policy: "Pull from the right" — finish the item closest to Done first

## 3. Issue Types

| Type | Description | Example |
|-----|----------|-------|
| Story | User story | "As an employee, I want to create a new service request" |
| Task | Technical task | "Docker Compose configuration" |
| Bug | Defect | "SLA calculation counts weekend hours" |
| Improvement | Improvement | "Dashboard load time optimization" |

## 4. Cards to Add (by week)

### Week 1 (Completed ✅)
- ITHD-1: Project scaffold and Maven configuration [Task] ✅
- ITHD-2: Domain models (User, ServiceRequest, Enums) [Task] ✅
- ITHD-3: Status transition machine (State Machine) [Story] ✅
- ITHD-4: SLA calculation service [Story] ✅
- ITHD-5: Repository layer [Task] ✅
- ITHD-6: TDD — Transition and SLA tests [Task] ✅
- ITHD-7: CI pipeline (GitHub Actions) [Task] ✅
- ITHD-8: Docker and docker-compose configuration [Task] ✅
- ITHD-9: Seed data (users) [Task] ✅

### Week 2 (Completed ✅)
- ITHD-10: ServiceRequestService — business logic layer [Story] ✅
- ITHD-11: UserService and CustomUserDetailsService [Story] ✅
- ITHD-12: Spring Security configuration [Task] ✅
- ITHD-13: AuthController — login/registration [Story] ✅
- ITHD-14: DashboardController — role-based dashboard [Story] ✅
- ITHD-15: ServiceRequestController — CRUD operations [Story] ✅
- ITHD-16: Thymeleaf UI — Kanban board view [Story] ✅
- ITHD-17: CSS and responsive design [Task] ✅
- ITHD-18: TDD — Service and Controller tests [Task] ✅

### Week 3 (Current)
- ITHD-19: Reporting service — flow metrics [Story]
- ITHD-20: Filtering and search API [Story]
- ITHD-21: SLA dashboard and statistics [Story]
- ITHD-22: AuditLog model and service [Story]
- ITHD-23: Priority Escalation [Story]
- ITHD-24: Kanban flow metric calculation [Task]
- ITHD-25: TDD — Report and Escalation tests [Task]

### Week 4
- ITHD-26: Notification system (in-app) [Story]
- ITHD-27: Email notification integration [Story]
- ITHD-28: Comment/note system [Story]
- ITHD-29: User profile management [Story]
- ITHD-30: TDD — Notification tests [Task]

### Week 5
- ITHD-31: Performance optimization (pagination, caching) [Improvement]
- ITHD-32: Security hardening (CSRF, XSS, rate limiting) [Improvement]
- ITHD-33: Integration tests [Task]
- ITHD-34: API documentation [Task]
- ITHD-35: Code coverage 80%+ target [Task]

### Week 6
- ITHD-36: Final bug fix and polish [Task]
- ITHD-37: Deployment guide and user manual [Task]
- ITHD-38: Presentation preparation [Task]
- ITHD-39: SRS documentation (final) [Task]

## 5. Kanban Flow Metrics (to show the instructor)

Each card must contain the following information:
- **Created date**: The date the card was created
- **Started date**: The date it was moved to "In Progress"
- **Completed date**: The date it was moved to "Done"
- **Cycle Time** = Completed - Started (days)
- **Lead Time** = Completed - Created (days)

### Creating a Report in Jira
1. **Board → Reports → Cumulative Flow Diagram** — Bottleneck analysis
2. **Board → Reports → Control Chart** — Cycle time distribution
3. **Dashboard widget** → add "Average Cycle Time"

### Bottleneck Analysis (to write in the report)
- If work piles up in Code Review → "We identified a review bottleneck and applied pair review"
- If work piles up in Testing → "We increased test automation"

## 6. Labels

| Label | Color | Use |
|-------|------|----------|
| `tdd` | Green | Cards developed with TDD |
| `security` | Red | Related to security |
| `performance` | Blue | Performance improvement |
| `ui` | Purple | Interface development |
| `backend` | Orange | Backend development |
| `documentation` | Gray | Documentation |
| `change-challenge` | Yellow | Change requested by the instructor |

## 7. Important Notes

- Reference the Jira card in every commit message: `ITHD-19: Add reporting service`
- Write the card number in every PR
- Update the board at least once a week
- Keep retrospective notes in Jira or Confluence
- **Flow metrics**: Throughput (cards moved to Done per week), average cycle time
