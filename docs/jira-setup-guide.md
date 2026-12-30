# Jira Kanban Board Setup Guide

> This is the plan from the start of the project. The real board uses the key KAN and four columns: To Do, In Progress, In Review and Done. The current rules are in [kanban-policy.md](kanban-policy.md).

## 1. Creating the Project

1. Create an account with the [Jira](https://www.atlassian.com/software/jira/free) free plan
2. **Create Project** → Select **Kanban** board
3. Project name: `IT Help Desk` | Key: `ITHD`
4. Invite the instructor: **Project Settings → People → Add people** and enter the instructor's email (Viewer role)

## 2. Workflow Definition

Board Settings → Columns:

| Column | WIP Limit | Description |
|--------|-----------|-------------|
| Backlog | - | Planned but not yet started work |
| Ready | 4 | Requirements and acceptance criteria defined, ready for development |
| In Progress | 3 | Active development + TDD (Red-Green-Refactor) |
| Code Review | 2 | PR opened, waiting for review |
| Testing | 2 | CI passed, under testing |
| Done | - | Completed, merged |

### WIP Limit Policy
- **WIP = 3** (In Progress): 4-person team, maximum 3 tasks in parallel
- **WIP = 2** (Code Review): To prevent review backlog
- **WIP = 2** (Testing): To prevent testing bottleneck
- When WIP is violated: Finish the current work before pulling new work
- Pull policy: "Pull from the right" — finish work closest to Done first

## 3. Issue Types

| Type | Description | Example |
|------|-------------|---------|
| Story | User story | "As an employee, I should be able to create a new service request" |
| Task | Technical task | "Docker Compose configuration" |
| Bug | Defect | "SLA calculation counts weekend hours" |
| Improvement | Enhancement | "Dashboard load time optimization" |

## 4. Cards to Add (by Week)

### Week 1 (Completed ✅)
- ITHD-1: Project scaffold and Maven configuration [Task] ✅
- ITHD-2: Domain models (User, ServiceRequest, Enums) [Task] ✅
- ITHD-3: Status transition state machine [Story] ✅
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
- ITHD-21: SLA Dashboard and statistics [Story]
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

## 5. Kanban Flow Metrics

The measured values are in [flow-metrics.md](flow-metrics.md).

## 6. Labels

| Label | Color | Usage |
|-------|-------|-------|
| `tdd` | Green | Cards developed with TDD |
| `security` | Red | Security-related |
| `performance` | Blue | Performance improvement |
| `ui` | Purple | UI development |
| `backend` | Orange | Backend development |
| `documentation` | Gray | Documentation |
| `change-challenge` | Yellow | Change requested by the instructor |

## 7. Important Notes

- Include Jira card reference in every commit message: `ITHD-19: Add reporting service`
- Write card number in every PR
- Update the board at least once a week
- Record retrospective notes in Jira or Confluence
- **Flow metrics**: Throughput (how many cards moved to Done per week), average cycle time
