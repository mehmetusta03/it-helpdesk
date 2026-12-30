# TDD Cycles — Red-Green-Refactor Evidence

**Project:** IT Help Desk and Service Request Workflow  
**Status:** All five cycles are done.

---

## Existing TDD Implementation (Commits `da979ec` and `99f703e`)

Five test classes were added in commit `da979ec` (Red phase) and their implementations in commit `99f703e` (Green phase). These commits were authored with AI assistance (Claude). The tests initially failed to compile due to an incorrect import path (`org.springframework.boot.test.mock.bean.MockBean` instead of `org.springframework.boot.test.mock.mockito.MockBean`), which was fixed in commits `942594e`–`756b504`.

### Test classes added:

| # | Test File | Business Rule | Commits |
|---|-----------|--------------|---------|
| 1 | `ResolutionNotesRequiredTest.java` | Resolution notes required before resolving (FR-14) | Red: `da979ec`, Green: `99f703e` |
| 2 | `ReopenLimitTest.java` | Max 3 reopens per request (FR-21) | Red: `da979ec`, Green: `99f703e` |
| 3 | `ManagerRoleRegistrationTest.java` | MANAGER role blocked from self-registration (FR-03) | Red: `da979ec`, Green: `99f703e` |
| 4 | `ResolutionNotesControllerTest.java` | Resolution notes endpoint validates input | Red: `da979ec`, Green: `99f703e` |
| 5 | `ReopenCountEntityTest.java` | A request counts how often it was reopened (FR-21) | Red: `da979ec`, Green: `99f703e` |

### Limitations:

- All five cycles share the same two commits — Red and Green phases were not committed separately per cycle.
- Written with AI assistance, not individually by team members.
- The initial Red commit (`da979ec`) did not compile due to the import error.
- They do not count as individual cycles. Those are listed below.

---

## Required: Individual TDD Cycles

Each team member must complete at least one TDD cycle with proper Red → Green → Refactor commits on a separate branch with PR review.

| # | Assigned To | Business Rule | Status |
|---|-------------|--------------|--------|
| 1 | Mehmet Usta | A manager changes the priority and chooses whether the SLA deadline is kept or restarted | Done (KAN-46, PR #19, [details](#cycle-1-priority-change-and-sla-deadline-mehmet-usta-kan-46)) |
| 2 | Utku Yüksel | Optimistic locking — concurrent edits rejected | Done (KAN-46, PR #23, [details](#cycle-2-optimistic-locking-for-concurrent-status-changes-utku-yüksel-kan-46)) |
| 3 | Ruhi Ensar Baştopçu | SLA breach audit entry written exactly once | Done (KAN-46, PR #25, [details](#cycle-3-sla-breach-written-to-the-audit-log-once-ruhi-ensar-baştopçu-kan-46)) |
| 4 | Burakhan Gültoplar | Role change recorded in audit log with actor | Done (KAN-46, PR #18, [details](#cycle-4-role-change-recorded-in-the-audit-log-burakhan-gültoplar-kan-46)) |
| 5 | Mehmet Usta | Login attempts count toward rate limit | Done (KAN-49, PR #21, [details](#cycle-5-sign-in-attempts-count-toward-the-rate-limit-mehmet-usta-kan-49)) |

### Cycle 1: Priority change and SLA deadline (Mehmet Usta, KAN-46)

| Field | Value |
|-------|-------|
| Branch | `feature/kan-46-escalation-deadline` |
| Pull request | #19 |
| Rule | A manager may raise or lower the priority of an unfinished request and chooses whether the deadline is kept or the SLA time starts again with the new priority. The SLA status follows the deadline. |
| Red | `911915a` (first version), `36ab997` (final version) |
| Green | `562fd56` |
| Refactor | None (see below) |

#### How the rule was found
The planned rule was "a priority change updates the deadline". Discussing it showed that no automatic rule fits:

| Option | Effect on a LOW request (72 h) escalated to MEDIUM (24 h) after 55 h |
|---|---|
| Count from the creation time | The new deadline is already in the past |
| Count from the change | The deadline moves from hour 72 to hour 79, although the priority went up |

Mehmet objected to counting from the creation time and proposed that the person who changes the priority decides.
The first Red put this choice on the automatic escalation of all requests. Mehmet then corrected the rule: the manager changes one request by hand,
and the automatic escalation does not touch the deadline. He also decided that managers may lower a priority.

#### Red
- `911915a`, CI run 52754665471: 236 tests, 5 failures. Written for the first version of the rule and replaced.
- `36ab997`, CI run 52756435613: 239 tests, 10 failures, 0 errors. All failures are the ten cases of `PriorityChangeTest`.
  Nine failed because the address or the form did not exist. `automaticEscalationKeepsTheDeadlineAndTheStatusFollowsIt` failed because
  the status was calculated from the shorter duration of the new priority and was BREACHED before the deadline (SRS section 9, item 15).

#### Green (`562fd56`)
- `POST /requests/{id}/priority` and a form that only managers see.
- `SlaService` measures the time between the SLA start and the deadline instead of the duration of the priority.
- V4 migration: column `sla_started_at` (empty means creation time) and audit action `PRIORITY_CHANGED`.
- The audit entry shows whether the deadline was kept. After a restart it also shows the previous deadline and status, so a breach stays visible.

CI run 52756757724: 239 tests, 0 failures; Docker, lifecycle and browser tests passed, also after an update with existing data.
Mehmet restarted the SLA time of a breached request in the browser: the status became ON_TRACK, and the technician did not see the form.

#### Refactor
No refactor commit: the rule is in one method, and `SlaService` changed in two lines.

#### AI assistance
Mehmet's part: the objection to the first rule, the idea to let the manager choose, the correction after the first Red, the decisions to keep the
automatic escalation and to allow lowering, and the browser test. Claude calculated the effects of the options, proposed the test cases, wrote the tests, the code and the documents.

### Cycle 2: Optimistic locking for concurrent status changes (Utku Yüksel, KAN-46)

| Field | Value |
|-------|-------|
| Branch | `feature/kan-46-concurrent-edit` |
| Pull request | [#23](https://github.com/mehmetusta03/it-helpdesk/pull/23) (approved by Mehmet after a test with Docker and two browser windows) |
| Rule | A status form submitted with an outdated request version must be rejected with a reload message; the newer request and its audit history must remain intact. |
| Red | `5645784` |
| Green | `32d3075` |
| Main integration | `1d961ae` (merge of `77ec3e7`, PR #21; Red and Green commits preserved) |
| Refactor | None (see below) |

#### Decisions and scenarios
The status form carries the version seen when its page was opened. The check applies only to `POST /requests/{id}/status`. Utku approved that a scheduled SLA update may invalidate the form and require a reload; clients that omit the version continue to use the existing authorization and transition rules. Other forms are unchanged.

Test class: `src/test/java/com/ithelpdesk/controller/ConcurrentEditTest.java` (MockMvc; H2 and Flyway; real form version when present).

| # | Scenario | Red | Green |
|---|----------|-----|-------|
| 1 | Requester tries to close an old resolution after the request was reopened and resolved again; new resolution and RESOLVED status are preserved. | Failed: CLOSED instead of RESOLVED | Passed |
| 2 | Assigned technician submits an old status form after a manager changes priority; priority remains CRITICAL and status remains OPEN. | Failed: IN_PROGRESS instead of OPEN | Passed |
| 3 | Stale submission shows a reload message, no success or new status audit entry; status form includes a hidden version. | Failed: success instead of error, 1 audit entry instead of 0, hidden version absent | Passed |
| 4 | After rejection, refresh the page and repeat the same transition; it succeeds. | Failed: the stale request had already applied IN_PROGRESS, making the retry invalid | Passed |
| 5 | If no change occurred after opening the page, the status change succeeds. | Passed | Passed |

#### Red (`5645784`)
The initial compilation failed because AssertJ overloads for FlashMap were ambiguous. The test types were corrected without altering the expected behaviour; only the compiling test was committed. Local Java 17 run (`mvn -B -Dtest=ConcurrentEditTest test`):
```
[ERROR] Tests run: 5, Failures: 4, Errors: 0, Skipped: 0
[INFO] BUILD FAILURE
```
CI [52771928598](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52771928598): 252 tests, 4 failures, 0 errors, 0 skipped; all four failures are the expected cases in ConcurrentEditTest. Docker and smoke jobs were skipped after build/test failure.

#### Green (`32d3075`)
- `@Version` on ServiceRequest increments the version when the entity changes and protects overlapping writes at database flush/commit.
- V5 adds a non-null BIGINT version column with default 0 (including existing rows); V1-V4 unchanged.
- Only the status form submits its original version. The service rejects stale versions before changing status or writing an audit record; the controller shows a reload message for stale submissions and optimistic lock conflicts. Missing versions retain the existing path.
- Local `mvn -B clean test`: 245 tests, 0 failures, 0 errors, 0 skipped. After merging the current main (`1d961ae`):
```
[INFO] Tests run: 252, Failures: 0, Errors: 0, Skipped: 0
[INFO] BUILD SUCCESS
```
ConcurrentEditTest: 5 tests, 0 failures, 0 errors, 0 skipped, with unchanged Red expectations.

**Browser verification (local H2, 30 December 2026):** ChatGPT operated two separate real browser processes (Chrome 159.0.8154.113 as the assigned technician, Edge 159.0.4402.78 as the manager) through the application UI using Playwright. The technician opened a synthetic OPEN/HIGH request at version 1; the manager changed priority to CRITICAL with the deadline kept (version 2). The stale status submission displayed "Talep bu sırada değişti, sayfayı yenileyin.", left status OPEN, preserved CRITICAL, and produced no STATUS_CHANGED entry. After reload, version 2 was submitted; the page showed "Durum güncellendi.", status became IN_PROGRESS, CRITICAL was preserved, and exactly one status audit entry was created. The temporary H2/environment/browser setup is outside the branch and is not committed. This was AI-assisted browser verification, not a personal manual test by Utku. Docker was unavailable locally; the CI smoke workflow is configured to fill PostgreSQL with the base branch and then start the new version using the same volume, validating migration V5 on existing data. Green CI [52778275545](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52778275545) on `c06981b`: 252 tests, 0 failures, 0 errors, 0 skipped; Build, Test & Coverage, Docker Image Build Check and Smoke Test (Docker Compose) all succeeded. Smoke logs show the base `77ec3e7` application and lifecycle ran against PostgreSQL, then the new application started healthy using the retained volume; lifecycle, 50 browser tests and restart with existing data passed. With Flyway and Hibernate schema validation enabled, the successful upgrade verifies V5 against the populated database; the individual migration log is not printed in the successful job. Security Scan [52778275518](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52778275518) also succeeded.

#### Refactor
No separate refactor commit was needed: the implementation adds one version field and a narrow check in the existing status-change path while preserving the legacy overload and all other forms.

#### AI assistance
Mehmet's Claude session proposed the five scenarios, which Utku read and approved before the Red test was written. Utku approved the rule, the scope limited to the status form, SLA-induced staleness and backward compatibility for missing versions, and authorized the Green phase and H2 alternative. ChatGPT wrote and ran the tests, implemented the code and migration, carried out the isolated H2 browser verification, and prepared the documentation at Utku's request. Mehmet reviewed the pull request.


### Cycle 3: SLA breach written to the audit log once (Ruhi Ensar Baştopçu, KAN-46)

| Field | Value |
|-------|-------|
| Branch | `feature/kan-46-sla-breach-audit` |
| Pull request | [#25](https://github.com/mehmetusta03/it-helpdesk/pull/25) |
| Rule | When a request misses its SLA deadline, one `SLA_BREACHED` entry is written. The same request with the same deadline is the same breach and gets no second entry. |
| Red | `8712048` |
| Green | `7fd61c1` |
| Refactor | None (see below) |

#### Decisions
| # | Question | Decision |
|---|----------|----------|
| 1 | The request is resolved late, before the refresh has run | Write the entry. The refresh does not look at resolved requests, so the breach would be lost. |
| 2 | The request is reopened with the same deadline | No second entry |
| 3 | A manager restarts the SLA time and the new deadline is missed too | A second entry |
| 4 | Who is the actor? | Empty, shown as "Sistem", also after a late resolution |
| 5 | A manager restarts the SLA time after the deadline, before the refresh has run | Write `SLA_BREACHED` with the old deadline first, then `PRIORITY_CHANGED` |

The entry shows the missed deadline. If the deadline is kept in a priority change, the next refresh writes the entry. Notifications do not change.

**Limit:** no entries are added for requests that were already BREACHED before this change was installed.

#### Scenarios
Test class: `src/test/java/com/ithelpdesk/service/SlaBreachAuditTest.java` (Spring Boot test with H2 and the Flyway migrations; the tests call the refresh themselves).

| # | Scenario | Expected | In Red |
|---|----------|----------|--------|
| 1 | First refresh after the deadline | One entry with the old status, the deadline and no actor | Failed |
| 2 | Two refreshes in a row | One entry | Failed |
| 3 | Resolved late before the refresh | One entry without an actor; the status entry still names the technician | Failed |
| 4 | Refresh, then resolved late | One entry | Failed |
| 5 | Refresh, resolved, reopened with the same deadline, refresh | One entry | Failed |
| 6 | Resolved in time, reopened after the deadline, refresh | One entry | Failed |
| 7 | Breach, SLA restarted, new deadline missed | Two entries with different deadlines | Failed |
| 8 | Deadline passed, SLA restarted before the refresh | `SLA_BREACHED`, then `PRIORITY_CHANGED` | Failed |
| 9 | Deadline passed, priority changed with the deadline kept | No entry at first, one after the refresh | Failed |
| 10 | No deadline missed | No entry | Passed |
| 11 | Breach notifications | Same as before | Passed |

Cases 10 and 11 passed from the start. They guard the Green step against extra entries and changed notifications.

#### Red (`8712048`)
Local run, `mvn -B clean test -Dtest=SlaBreachAuditTest`:
```
[ERROR] Tests run: 11, Failures: 9, Errors: 0, Skipped: 0
[ERROR]   SlaBreachAuditTest.firstRefreshAfterTheDeadlineWritesOneEntry:111->assertOneBreach:97 
Expected size: 1 but was: 0 in:
[ERROR]   SlaBreachAuditTest.missingTheDeadlineAgainAfterARestartWritesASecondEntry:191 
Expected size: 2 but was: 0 in:
```
CI run [52796294996](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52796294996): 267 tests, 9 failures (the same nine), 0 errors.

#### Green (`7fd61c1`)
- `ServiceRequestService.recordBreach` is the only place that writes the entry. The refresh, `changeStatus` (late resolution) and `changePriority` (restart) call it.
- It compares the deadline with the existing `SLA_BREACHED` entries of the request. No migration was needed.
- The first version, which was not committed, failed in the existing `ServiceRequestServiceTest.refreshNotifiesOnlyOnSlaTransitions`: a request without a deadline caused a NullPointerException. The code was corrected; no test was changed.

Local run of all tests in two parts: 80 + 187 = 267 tests, 0 failures, 0 errors.
CI run [52797612154](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52797612154): 267 tests, 0 failures, 0 errors; the Docker build and the smoke test passed too.

PostgreSQL check by Claude: a separate Docker copy of this version with two overdue requests put into the database. The first refresh wrote one entry for each, the following refreshes wrote none.

**Browser test (30 December 2026):** done by Ensar in Chrome, signed in as the demo manager, on the separate Docker copy above. Claude prepared two more requests with a deadline that had already passed, so nobody waited for a real SLA time to run out, and wrote the steps. Claude then compared the result with the app's log and database.

| Step | Seen in the audit log |
|------|-----------------------|
| Open the page, open it again after a refresh | One `SLA_BREACHED` for each request, performed by "Sistem", with the missed deadline |
| Request #4: HIGH to LOW, SLA time restarted | `PRIORITY_CHANGED` added, no new `SLA_BREACHED` |
| Request #3: resolve, reopen, open the page after the next refresh | `STATUS_CHANGED` and `REQUEST_REOPENED` added, still one `SLA_BREACHED` |

Not tried in the browser: a late resolution before the refresh, a restart before the refresh, and missing the new deadline after a restart. SlaBreachAuditTest covers them.

**Review test:** Mehmet ran the branch with Docker and moved the dates of a request back in the database. One `SLA_BREACHED` entry appeared. He then changed the priority twice, first with the deadline kept, then with a restart: only `PRIORITY_CHANGED` entries were added.

#### Refactor
No refactor commit: the rule is in one method since the Green step, and each of the three callers needed only a call to it.

#### AI assistance
Claude read the code, proposed the five decisions and the 11 scenarios, wrote the test, the code and the documents, and ran the tests. Mehmet looked at the proposed decisions with his own Claude and added notes: tell breaches apart by the deadline, show it in the entry,
the order in decision 5, no change to the notifications, and a test with two refreshes in a row. Ensar approved the decisions and the scenarios before the test was written, and asked for one shared method and for the limit to be documented.

### Cycle 4: Role change recorded in the audit log (Burakhan Gültoplar, KAN-46)

| Field | Value |
|-------|-------|
| Branch | `feature/kan-46-role-change-audit` |
| Pull request | #18 |
| Rule | When a manager changes a user's role on `/manager/users`, one audit entry is written: action `ROLE_CHANGED`, entityType `"User"`, entityId = the user's id, old and new role (enum names), and the manager. A rejected change (the manager's own role, a technician with unfinished requests) and choosing the same role again write no entry. `details` stays empty, and the on-screen messages do not change. |
| Red | `95f9007` |
| Green | `23b4ac0` |
| Refactor | None (see below) |

#### Scenarios
The scenarios were agreed before the test was written. Scenarios 1 to 5 were proposed by Claude, scenario 6 came from Mehmet's Claude session; Burakhan reviewed and accepted them.
Test class: `src/test/java/com/ithelpdesk/service/RoleChangeAuditTest.java` (MockMvc on the same endpoint as the page).

| # | Test | Expected | In Red |
|---|------|----------|--------|
| 1 | `successfulRoleChangeWritesOneEntry` | EMPLOYEE → TECHNICIAN writes one entry with all fields | Failed |
| 2 | `managerChangingTheirOwnRoleWritesNothing` | Rejected, no entry | Passed |
| 3 | `technicianWithUnfinishedRequestsWritesNothing` | Rejected, no entry | Passed |
| 4 | `choosingTheSameRoleAgainWritesNothing` | No entry | Passed |
| 5 | `nonManagersAreForbiddenAndWriteNothing` | HTTP 403, no entry | Passed |
| 6 | `twoChangesInARowWriteTwoEntriesWithTheRoleAtThatTime` | Two entries: EMPLOYEE → TECHNICIAN, then TECHNICIAN → MANAGER | Failed |

Cases 2 to 5 passed from the start, because nothing was written to the audit log yet. They guard the Green step against writing too many entries; case 4 in particular needs the explicit "role really changed" check.

#### Red (`95f9007`)
The test compiles: `ROLE_CHANGED` did not exist in `AuditAction` yet, so it is compared as text (`getAction().name()`).
Local run, `mvn -B clean test -Dtest=RoleChangeAuditTest`:
```
[ERROR] Tests run: 6, Failures: 2, Errors: 0, Skipped: 0
[ERROR]   RoleChangeAuditTest.successfulRoleChangeWritesOneEntry:93 
Expected size: 1 but was: 0 in:
[ERROR]   RoleChangeAuditTest.twoChangesInARowWriteTwoEntriesWithTheRoleAtThatTime:147 
Expected size: 2 but was: 0 in:
```
CI run 52735163801: 229 tests, 2 failures (the same two), 0 errors.

#### Green (`23b4ac0`)
- `AuditAction.ROLE_CHANGED`.
- `UserService.changeRole` keeps the old role in a variable before `setRole` and, only when the role really changes, calls `AuditLogService.log(ROLE_CHANGED, "User", id, oldRole, newRole, null, manager)`. Rejected changes throw before this point.
- `V3__add_role_changed_audit_action.sql` drops `audit_logs_action_check` and recreates it with the eight existing values plus `ROLE_CHANGED`. V1 and V2 are unchanged.

**Without the V3 migration** the same two tests still failed. The tests build the H2 schema from the same Flyway migrations, so H2 also enforces the constraint:
```
org.h2.jdbc.JdbcSQLIntegrityConstraintViolationException: Check constraint violation: "AUDIT_LOGS_ACTION_CHECK: "
```
With V3:
- Local `mvn -B clean test`: 229 tests, 0 failures, 0 errors (`RoleChangeAuditTest`: 6 tests, 0 failures).
- CI run 52739640231: 229 tests, 0 failures, 0 errors; all checks green, including the Docker Compose smoke test.
- PostgreSQL (`docker compose up --build`): Flyway applied V3. Burakhan changed a role in the browser and found one `ROLE_CHANGED` entry on the Audit Logs page.

`UserServiceTest` needed no `AuditLogService` mock, because it does not call `changeRole`.

#### Refactor
No refactor commit: the change is six lines in one method and follows the pattern of the other services (`auditLogService.log(...)` with the entity type as text). Turning the entity type texts into constants would mean changing other services without changing behaviour, which is outside KAN-46.

#### AI assistance
This cycle was carried out with the help of Claude (Claude Code). Scenarios 1 to 5 were proposed by Claude, scenario 6 came from Mehmet's Claude session; Burakhan reviewed and accepted them. Claude also proposed writing the roles as enum names, leaving `details` empty and keeping the on-screen messages unchanged; Burakhan approved these proposals. Claude wrote the test, the code and the migration and ran the tests. Burakhan tested the change in the browser and approved each step before it was committed.

### Cycle 5: Sign-in attempts count toward the rate limit (Mehmet Usta, KAN-49)

| Field | Value |
|-------|-------|
| Branch | `feature/kan-49-login-rate-limit` |
| Pull request | #21 |
| Rule | One address may make 10 sign-in attempts per minute; the next one gets HTTP 429. Changing `X-Forwarded-For` does not reset a limit unless the request comes from a trusted proxy. |
| Red | `5d6fe41` |
| Green | `3d037a6` |
| Refactor | None: the filter was rewritten in the Green step |

- **Red**, CI run 52764295892: 245 tests, 5 failures, all in `LoginRateLimitTest`. The filter ran after Spring Security, which answers `POST /login` itself, so no attempt was counted.
  `openingTheLoginPageIsNotAnAttempt` passed from the start and guards against counting too much.
- **Green**: the filter runs first, counts attempts separately and takes the last address that a trusted proxy added.
  `styleSheetsAndScriptsAreNotCounted` was added in this step, together with its code.
- **Topics exchanged:** this rule was first planned for Ensar. Mehmet took it over; Ensar's topic is now cycle 3.
- **AI assistance:** Claude wrote the tests, the code and the documents at Mehmet's request, based on the acceptance criteria of KAN-49. This is not an individual cycle of Ensar or Utku.

### Process for each cycle:

1. Create branch: `feature/kan-xx-short-name`
2. Write failing test — must compile but fail for the correct reason
3. Commit Red phase, record test output
4. Implement minimum code to pass
5. Commit Green phase
6. Refactor if needed, or document why not
7. Open PR, reviewed by a different team member
