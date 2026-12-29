# Process Improvements

**Project:** IT Help Desk and Service Request Workflow  
**Methodology:** Kanban

---

## Improvement 1: Enabling Branch Protection and Code Review

### Before (Weeks 1–5)

PRs #1–#5 were merged directly by their authors without code review. No branch protection rules were enabled on `main`. Two significant bugs — notification ownership bypass (DEF-02) and manager self-registration (DEF-03) — made it into the codebase without being caught by review.

| Metric | Value |
|--------|-------|
| PRs merged without review | 5 out of 5 (100%) |
| Security bugs merged unreviewed | 2 (DEF-02, DEF-03) |
| Branch protection enabled | No |

### Action Taken

The team decided to enable branch protection on `main` requiring at least one approving review and passing CI before merge. PRs #6–#10 are the first batch to go through this process.

### Expected After

| Metric | Target |
|--------|--------|
| PRs merged without review | 0% |
| Required approvals | At least 1 |
| CI must pass before merge | Yes |

**Evidence:** GitHub branch protection settings and PR review comments on PRs #6–#10.

---

## Improvement 2: Security-Focused Integration Tests After Authorization Bugs

### Before (Weeks 1–4)

The test suite focused on functional correctness. Authorization was tested only at the Spring Security configuration level. Endpoint-level ownership checks had no test coverage.

| Metric | Value |
|--------|-------|
| Security-related defects found | 2 (DEF-02: notification ownership bypass, DEF-03: manager registration) |
| Endpoints with ownership test coverage | 0 |

### Action Taken (Week 5–6)

After discovering DEF-02 and DEF-03, the team added integration tests verifying that cross-user access is rejected. The tests are in `Week6RegressionTest.java`:

- `anotherUserCannotMarkNotificationRead()` — verifies 403 for wrong user
- `evenManagerCannotDeleteSomeoneElsesNotification()` — verifies 403 even for managers
- `ownerCanReadAndDeleteOwnNotification()` — positive case

### After (Week 6)

| Metric | Value |
|--------|-------|
| Security-related defects found after policy | 0 |
| Endpoints with ownership test coverage | Notifications (read, delete) |
| Security regression tests | 3 methods in `Week6RegressionTest` |

**Evidence:** `Week6RegressionTest.java` test methods and CI pipeline results on `main` (commit `756b504`).
