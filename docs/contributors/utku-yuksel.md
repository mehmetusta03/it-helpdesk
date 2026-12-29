# Contributor: Utku Yüksel

| Field | Details |
|------|-------|
| **Full name** | Utku Yüksel |
| **Student ID** | 220315027 |
| **GitHub** | @utku-yuksel |
| **Jira** | (Jira account to be added) |
| **Role** | Backend Developer / Test Engineer |

## Areas of Responsibility

- Backend service development
- Writing unit and integration tests
- Applying TDD (Test-Driven Development)
- Database optimization
- Code quality and code review

## Weekly Contributions

### Week 1 (25 Nov - 1 December)
- [x] Cloning the project and setting up the development environment
- [x] Studying the domain model and repository structure
- [x] Understanding the test framework infrastructure

### Week 2 (2 - 8 December)
- [x] Additional tests for the service layer
- [x] Edge case test scenarios
- [x] H2 test database configuration

### Week 3 (9 - 15 December)
- [x] ReportingService tests
- [x] EscalationService tests
- [x] AuditLog integration tests

### Week 4 (16 - 22 December)
- [x] Notification service development (SLA warning, breach and priority escalation)
- [x] Email service integration (Spring Mail, event templates and user preferences)
- [x] Notification tests (SLA transitions, user preferences, transaction rollback and SMTP failure)

### Week 5 (23 - 29 December)
- [x] Integration test suite (KAN-26) — request lifecycle, authorization checks, internal notes, notifications and manager reports with MockMvc. The registration form, filters and pagination were verified with MVC and JPA slice tests.
- [x] Performance tests — the filtered list and the technician queue were measured on H2 with 1,000 requests. For each query, 30 measurements were taken after 5 warm-up rounds. With 20 records per page, both scenarios met the limits of 500 ms p95 and at most 4 SQL queries.
- [x] Code coverage analysis and improvement (KAN-28) — with tests for the request screen, SLA boundaries and reporting, JaCoCo line coverage rose from 84.67% to 93.10% and branch coverage from 72.54% to 81.34%.

165 tests passed when `mvn -B clean verify` was run with Java 17. The coverage report is generated in `target/site/jacoco/index.html`. To repeat the performance measurements, see the `PERF` lines in the output of `mvn -Dtest=ServiceRequestPerformanceTest test`.

### Week 6 (30 December - 5 January) — Completed early on 28 December
- [x] Regression tests — added six HTTP integration tests and two service unit tests. Final Java 17/Maven verification: all 187 passed.
- [x] Test report — [Week 6 regression report](../week6-regression-report.md) documents actual baseline, red and green runs, coverage and limitations.
- [x] Bug-fix support — resolved SRS issues 8 and 9: notification recipient ownership and missing REOPENED board column. Updated SRS traceability and notification diagrams.

AI-assisted implementation and verification are documented in the report; individual review and explanation remain the student's responsibility.

## Commit Schedule

| Day | Planned work |
|-----|-------------|
| Monday | Writing tests, backend development |
| Wednesday | Bug fix, code review |
| Friday | Integration tests, refactoring |
