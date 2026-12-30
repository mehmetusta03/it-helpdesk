# Defect Log

**Project:** IT Help Desk and Service Request Workflow  
**Period:** Weeks 1–6 (Fall 2026)

---

## DEF-01: REOPENED Requests Missing from Kanban Board

| Field | Detail |
|-------|--------|
| **Symptom** | After a request was reopened, it disappeared from the dashboard and Kanban board views. |
| **Discovery** | Manual testing during Week 5 |
| **Root Cause** | Thymeleaf templates for `/dashboard` and `/kanban` only rendered four status columns (OPEN, IN_PROGRESS, RESOLVED, CLOSED). REOPENED was not included. |
| **Severity** | High — reopened requests invisible on workflow views |
| **Fix** | Added REOPENED column to both board templates. |
| **Regression Test** | `Week6RegressionTest.reopenedRequestRemainsVisibleInBothBoardsUntilWorkResumes()` |

---

## DEF-02: Notification Ownership Bypass

| Field | Detail |
|-------|--------|
| **Symptom** | Any authenticated user could mark or delete another user's notification via direct URL. |
| **Discovery** | Code review during Week 5 |
| **Root Cause** | `NotificationService` looked up by ID only, without verifying the authenticated user was the recipient. |
| **Severity** | High — privacy/authorization violation |
| **Fix** | Modified lookup to match both notification ID and authenticated user's ID. |
| **Regression Tests** | `Week6RegressionTest.anotherUserCannotMarkNotificationRead()`, `Week6RegressionTest.evenManagerCannotDeleteSomeoneElsesNotification()` |

---

## DEF-03: Manager Role Selectable at Self-Registration

| Field | Detail |
|-------|--------|
| **Symptom** | MANAGER role appeared in the registration dropdown. A new user could register as a manager. |
| **Discovery** | Manual testing during Week 5 |
| **Root Cause** | Registration form populated from `Role.values()` without filtering. Server-side did not validate the role. |
| **Severity** | Critical — privilege escalation |
| **Fix** | Implemented via TDD (Red: `da979ec`, Green: `99f703e`): the server rejected the MANAGER role. Completed on 30 December (KAN-37): registration creates EMPLOYEE accounts only. |
| **Regression Test** | `ManagerRoleRegistrationTest`, `AccountRolesIntegrationTest` |

---

## DEF-04: CI Pipeline Failure — Incorrect MockBean Import

| Field | Detail |
|-------|--------|
| **Symptom** | CI pipeline failed with `package org.springframework.boot.test.mock.bean does not exist` after TDD tests were added. |
| **Discovery** | GitHub Actions CI pipeline, 29 December 2026 |
| **Root Cause** | TDD test files used `org.springframework.boot.test.mock.bean.MockBean` instead of the correct `org.springframework.boot.test.mock.mockito.MockBean` for Spring Boot 3.2.x. |
| **Severity** | High — blocked all CI builds |
| **Fix** | Corrected import paths in commits `942594e`–`756b504`. Also added missing `@MockBean CustomUserDetailsService` and `@Import(SecurityConfig.class)` to `ManagerRoleRegistrationTest`. |
| **Prevention** | CI must pass before merging any PR (branch protection rule). |

---

## DEF-05: Times Shown Three Hours Early

| Field | Detail |
|-------|--------|
| **Symptom** | A deadline set at about 16:20 was shown as 13:20. All dates in the application were three hours early. |
| **Discovery** | Mehmet Usta, browser test of KAN-46, 30 December 2026 |
| **Root Cause** | The container runs in UTC and no time zone was set. Dates are saved without a zone, so they were saved and shown in UTC. CI also runs in UTC, so no test noticed the difference. |
| **Severity** | Medium: durations were correct, but users read a wrong deadline |
| **Fix** | `docker-compose.yml` sets the time zone (`HELPDESK_TIMEZONE`, default `Europe/Istanbul`). Dates saved before the fix are not converted. |
| **Regression Test** | "creation time is local time" in `scripts/smoke/lifecycle.py`, run in CI against the Docker setup |

---

## DEF-06: Audit Log Shows the Oldest Entry First

| Field | Detail |
|-------|--------|
| **Symptom** | New entries appeared at the end of the audit log page, so the latest action was hard to find. |
| **Discovery** | Mehmet Usta, browser test of KAN-46, 30 December 2026 |
| **Root Cause** | The page read all entries without a sort order. |
| **Severity** | Low |
| **Fix** | `AuditLogService.getAll()` sorts by time, newest first. |
| **Regression Test** | `AuditLogIntegrationTest.auditPageListsTheNewestEntryFirst()` |

---

## DEF-07: Merges Left `main` with Failing Tests

| Field | Detail |
|-------|--------|
| **Symptom** | After pull requests 6 to 10 were merged, the build failed and then 6 of 251 tests failed. |
| **Discovery** | CI, 29 December 2026 |
| **Root Cause** | The pull requests changed the same files. Claude resolved the conflicts wrongly while merging for Mehmet, and the merges were pushed without a review and without waiting for CI. |
| **Severity** | High: nobody could build on `main` |
| **Fix** | Commit `9ed1ee9` restored the last working version. The merged work stays in the Git history. |
| **Prevention** | Protected `main` (one approval, three green checks) and one pull request at a time. See [process-improvement.md](process-improvement.md). |

---

## DEF-08: Release Tag v1.0.0 Cannot Be Built

| Field | Detail |
|-------|--------|
| **Symptom** | `docker compose build` fails for the tag `v1.0.0`: two test files do not compile. |
| **Discovery** | Rollback test, 30 December 2026 (KAN-47) |
| **Root Cause** | The tag was set on `cf15c6e` on 29 December, while CI on `main` was red. |
| **Severity** | High for users of that tag. `main` is not affected. |
| **Fix** | Release v1.0.1 from a green commit (KAN-52). The old tag stays, so that the history is not changed. |
| **Prevention** | A tag is set only after all checks on that commit are green. The release workflow checks this. |

---

## Pattern Analysis

| Pattern | Occurrences | Prevention |
|---------|-------------|------------|
| Missing authorization checks | DEF-02, DEF-03 | Security integration tests added in Week 6 |
| Template-domain mismatch | DEF-01 | Board rendering tests verify all five statuses |
| Incorrect test dependencies | DEF-04 | CI check required before merge |
| Integration without review or CI | DEF-07 | Protected `main` |
| Display errors that need a person to notice | DEF-05, DEF-06 | Browser check by a team member for each change to a page |
