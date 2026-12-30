# Contributor: Utku Yüksel

| Field | Information |
|-------|-------------|
| **Full Name** | Utku Yüksel |
| **Student ID** | 220315027 |
| **GitHub** | YUKSELutku |
| **Jira** | (Jira account to be added) |
| **Role** | Backend Developer / Test Engineer |

## Areas of Responsibility

- Backend service development
- Unit test and integration test writing
- TDD (Test-Driven Development) implementation
- Database optimization
- Code quality and code review

## Weekly Contributions

### Week 1 (25 Nov - 1 Dec)
- [x] Clone the project and set up the development environment
- [x] Review domain model and repository structure
- [x] Understand the test framework infrastructure

### Week 2 (2 - 8 Dec)
- [x] Additional tests for the service layer
- [x] Edge case test scenarios
- [x] H2 test database configuration

### Week 3 (9 - 15 Dec)
- [x] ReportingService tests
- [x] EscalationService tests
- [x] AuditLog integration tests

### Week 4 (16 - 22 Dec)
- [x] Notification service development (SLA warning, breach and priority escalation)
- [x] Email service integration (Spring Mail, event templates and user preferences)
- [x] Notification tests (SLA transitions, user preferences, transaction rollback and SMTP error)

### Week 5 (23 - 29 Dec)
- [x] Integration test suite (KAN-26) — Request lifecycle with MockMvc, authorization checks, internal notes, notifications and manager reports. Registration form, filters and pagination verified with MVC and JPA slice tests.
- [x] Performance tests — Filtered list and technician queue measured with 1,000 requests on H2. 30 measurements taken after 5 warm-up rounds for each query. Both scenarios met the 500 ms p95 and maximum 4 SQL queries limit on a 20-record page.
- [x] Code coverage analysis and improvement (KAN-28) — JaCoCo line coverage increased from 84.67% to 93.10% and branch coverage from 72.54% to 81.34% with request detail, SLA boundary and reporting tests.

Running `mvn -B clean verify` with Java 17 resulted in 165 passing tests. The coverage report is generated at `target/site/jacoco/index.html`. To reproduce the performance measurements, check the `PERF` lines in the output of `mvn -Dtest=ServiceRequestPerformanceTest test`.

### Week 6 (30 Dec - 5 Jan) — Completed early on 28 December
- [x] Reviewed PRs #11 to #15 (comments) and approved #19
- [ ] **KAN-46** — TDD cycle: concurrent edits
- [x] Regression tests — added six HTTP integration tests and two service unit tests. Final Java 17/Maven verification: all 187 passed.
- [x] Test report — [Week 6 regression report](../week6-regression-report.md) documents actual baseline, red and green runs, coverage and limitations.
- [x] Bug-fix support — resolved SRS issues 8 and 9: notification recipient ownership and missing REOPENED board column. Updated SRS traceability and notification diagrams.

AI-assisted implementation and verification are documented in the report; individual review and explanation remain the student's responsibility.

## Activity Breakdown

> The hours and percentages are estimates written on 29 December 2026 without time records. **Each member has to confirm or correct their own figures.**

| Activity | Hours (approx.) | Percentage |
|----------|---------------:|----------:|
| Requirements & Design | 6 | 11% |
| Implementation | 16 | 30% |
| Testing | 24 | 44% |
| Code Review | 8 | 15% |

- **Requirements & Design:** Domain model and repository structure review, test framework infrastructure analysis, SRS traceability updates (issues 8 & 9)
- **Implementation:** Notification service development (SLA warning, breach, priority escalation), email service integration (Spring Mail, event templates, user preferences), bug fixes for notification recipient ownership and REOPENED board column
- **Testing:** Service layer tests, edge case scenarios, ReportingService/EscalationService/AuditLog tests, integration test suite (MockMvc lifecycle, authorization, filters, pagination), performance tests (1,000 requests, 30 measurements), JaCoCo coverage improvement (line 84.67% → 93.10%, branch 72.54% → 81.34%), regression tests (6 HTTP + 2 unit)
- **Code Review:** Code reviews, refactoring sessions

## Commit Schedule

| Day | Planned Work |
|-----|-------------|
| Monday | Test writing, backend development |
| Wednesday | Bug fix, code review |
| Friday | Integration tests, refactoring |
