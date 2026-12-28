# Week 6 Regression Test and Defect Resolution Report

**Project:** IT Help Desk & Service Request Workflow — Group 4 / Team 37
**Work package:** Regression tests, test report, bug-fix support (Utku Yüksel's contribution plan)
**Execution date:** 28 December 2026 (ahead of the planned Week 6 window)
**Baseline revision:** fd59d4bdfea8ad049de120b1d07c4a007f63b4d2

## Scope and acceptance criteria

| Requirement / issue | Regression acceptance criteria | Automated evidence |
|---|---|---|
| FR-94 / SRS issue 8 | Only the authenticated recipient may mark or delete their own notification; foreign or missing IDs must not mutate a record or expose its existence. | Week6RegressionTest (foreign read, manager foreign delete, owner read/delete); NotificationServiceTest (scoped lookup, deletion) |
| FR-60 / SRS issue 9 | A reopened request is visible in both boards, absent from the resolved column, and moves to IN_PROGRESS when work resumes. | Week6RegressionTest; ServiceRequestServiceTest |
| FR-13 / pagination guard | A negative dashboard page is clamped to 0 and oversized page size to 50. | Week6RegressionTest (actual model Page number and size) |
| Unknown authenticated route | An unmapped URL returns HTTP 404 rather than redirecting to the dashboard. | Week6RegressionTest; OpenApiDisabledTest |

## Actual execution

Java 17 (Zulu JDK 17), Maven 3.9.11, Spring test profile, H2 and synthetic fixtures. Maven ran offline with the existing dependency cache. No live customer data, production service or mail server was used.

| Run | Command | Total | Passed | Failed | Errors | Skipped |
|---|---|---:|---:|---:|---:|---:|
| Baseline (28 Dec, 15:47 TRT) | mvn -B clean verify | 179 | 179 | 0 | 0 | 0 |
| Red (28 Dec, 15:48 TRT, new test file only) | mvn -B -Dtest=Week6RegressionTest test | 6 | 3 | 3 | 0 | 0 |
| Green full regression (28 Dec, 15:50 TRT) | mvn -B clean verify | 187 | 187 | 0 | 0 | 0 |

The final build produced the application JAR and JaCoCo report. Six HTTP integration tests and two service tests were added; existing tests were updated to match the recipient-scoped service contract.

### Red-to-green evidence

- Foreign notification read and manager foreign notification deletion initially reported success rather than an error. After the scoped query and guarded handlers were implemented, both tests passed and the persisted records remained unchanged.
- The reopened-request test initially failed because the column did not exist. After adding the fifth column to both templates and explicitly querying REOPENED, it passed for both views, including movement back to IN_PROGRESS.
- Owner read/delete, pagination clamping and authenticated 404 already passed with the baseline and remained green. No failure is attributed to those checks.

### Coverage and performance

| JaCoCo metric | Baseline | Final |
|---|---:|---:|
| Line | 1,007 / 1,087 (92.64%) | 1,025 / 1,097 (93.44%) |
| Branch | 245 / 302 (81.13%) | 245 / 302 (81.13%) |

The existing performance suite passed against 1,000 synthetic H2 requests, 5 warm-up rounds and 30 measurements, with 20 records per page. Final p95 was 0.99 ms for the filtered list and 1.58 ms for the technician queue, at most 4 SQL queries each. These are local query measurements, not production PostgreSQL or concurrent-user results.

## Defect disposition

- **Issue 8 — notification ownership:** fixed for individual mark-read and delete. Both use the authenticated recipient in the lookup; foreign and nonexistent IDs share the same error. Mark-all-read already queries only the recipient's records.
- **Issue 9 — reopened requests missing from board:** fixed in the board service, dashboard, Kanban template and desktop grid. Existing responsive breakpoints remain in place.
- Other open limitations in SRS section 9 are not claimed resolved. This report does not establish production readiness, browser cross-device behavior on the new layout, security scan results for this revision, client review, or a PostgreSQL load test.

## Reproduction

On a machine with Java 17 and Maven:

    mvn -B -Dtest=Week6RegressionTest test
    mvn -B clean verify

Inspect target/surefire-reports and target/site/jacoco/index.html (and jacoco.csv). Consult the CI run for the pushed revision separately.

## Assistance and verification record

OpenAI ChatGPT assisted with identifying the two already-documented defects, drafting regression tests, implementing fixes, and preparing this report. The actual local runs reproduced three failures before the production changes and passed all 187 tests afterward. No human attendance, manual review, invented timestamps, or fabricated CI run is claimed. The student remains responsible for reviewing the implementation and explaining the evidence and limitations.
