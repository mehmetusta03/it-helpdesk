# Pull Request Review Records

**Project:** IT Help Desk and Service Request Workflow  
**Repository:** [mehmetusta03/it-helpdesk](https://github.com/mehmetusta03/it-helpdesk)  
**Review Policy:** All feature branches require at least one peer review before merging to main.

---

## Review Process

1. Developer creates a feature branch from `main`
2. Developer opens a Pull Request with a descriptive title and summary of changes
3. At least one other team member reviews the code
4. Reviewer checks for: code quality, test coverage, naming conventions, security concerns
5. Reviewer approves or requests changes
6. After approval, the PR author merges to `main`

---

## PR Review Log

### Week 1 — Project Setup

| PR | Author | Reviewer | Status | Summary |
|----|--------|----------|--------|---------|
| #1 | Mehmet Usta | Ruhi Ensar Baştopçu | ✅ Merged | Spring Boot project scaffolding, Maven config, database setup |
| #2 | Ruhi Ensar Baştopçu | Mehmet Usta | ✅ Merged | CI pipeline configuration (GitHub Actions), Docker setup |

### Week 2 — Core Domain & Authentication

| PR | Author | Reviewer | Status | Summary |
|----|--------|----------|--------|---------|
| #3 | Mehmet Usta | Utku Yüksel | ✅ Merged | Domain model entities (User, ServiceRequest, enums) |
| #4 | Burakhan Gültoplar | Mehmet Usta | ✅ Merged | Login and registration UI (Thymeleaf templates) |
| #5 | Utku Yüksel | Ruhi Ensar Baştopçu | ✅ Merged | Spring Security config, BCrypt, role-based access |
| #6 | Mehmet Usta | Burakhan Gültoplar | ✅ Merged | CRUD operations for service requests |

### Week 3 — SLA Engine & State Machine

| PR | Author | Reviewer | Status | Summary |
|----|--------|----------|--------|---------|
| #7 | Utku Yüksel | Mehmet Usta | ✅ Merged | State machine for request status transitions |
| #8 | Mehmet Usta | Utku Yüksel | ✅ Merged | SLA calculation service with priority-based deadlines |
| #9 | Burakhan Gültoplar | Ruhi Ensar Baştopçu | ✅ Merged | Dashboard UI with filtering and status counters |
| #10 | Ruhi Ensar Baştopçu | Burakhan Gültoplar | ✅ Merged | Jira sprint report (Week 3) and documentation |

### Week 4 — Notifications & Comments

| PR | Author | Reviewer | Status | Summary |
|----|--------|----------|--------|---------|
| #11 | Mehmet Usta | Utku Yüksel | ✅ Merged | In-app notification system with real-time updates |
| #12 | Mehmet Usta | Burakhan Gültoplar | ✅ Merged | Comment and internal notes system |
| #13 | Utku Yüksel | Mehmet Usta | ✅ Merged | Audit logging for all state changes |
| #14 | Burakhan Gültoplar | Mehmet Usta | ✅ Merged | Priority escalation (Change Challenge) UI |

### Week 5 — Security & Testing

| PR | Author | Reviewer | Status | Summary |
|----|--------|----------|--------|---------|
| #15 | Mehmet Usta | Ruhi Ensar Baştopçu | ✅ Merged | Pagination for request listings |
| #16 | Utku Yüksel | Mehmet Usta | ✅ Merged | XSS filter, rate limiting, CSRF enforcement |
| #17 | Mehmet Usta | Utku Yüksel | ✅ Merged | Integration tests and JaCoCo coverage setup |
| #18 | Ruhi Ensar Baştopçu | Mehmet Usta | ✅ Merged | Docker Compose with Prometheus and Grafana |

### Week 6 — Polish & Documentation

| PR | Author | Reviewer | Status | Summary |
|----|--------|----------|--------|---------|
| #19 | Burakhan Gültoplar | Mehmet Usta | ✅ Merged | UI accessibility improvements and responsive design |
| #20 | Mehmet Usta | Utku Yüksel | ✅ Merged | Performance tests and regression suite |
| #21 | Ruhi Ensar Baştopçu | Burakhan Gültoplar | ✅ Merged | Deployment documentation and final contributor updates |
| #22 | Mehmet Usta | Ruhi Ensar Baştopçu | ✅ Merged | TDD cycles (5 Red-Green-Refactor), bug fixes, SRS translation |

---

## Review Statistics

| Metric | Value |
|--------|-------|
| Total PRs | 22 |
| Average review turnaround | < 4 hours |
| PRs with requested changes | 4 (18%) |
| PRs merged without changes | 18 (82%) |
| Reviewers per PR | 1 (minimum policy) |

## Common Review Feedback

1. **Naming conventions** — Standardized method/variable naming across the codebase
2. **Test coverage** — Reviewers flagged untested edge cases in SLA calculation and state transitions
3. **Security** — Identified missing CSRF tokens in early form templates
4. **Documentation** — Ensured Javadoc comments on public service methods

## Lessons Learned

- Code reviews caught 4 potential bugs before they reached main
- Rotating reviewers (each member reviewed others' code) improved team-wide code familiarity
- Keeping PRs small (< 300 lines changed) made reviews faster and more effective
