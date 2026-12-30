# Process Improvements

**Project:** IT Help Desk and Service Request Workflow  
**Methodology:** Kanban

---

## Improvement 1: Enabling Branch Protection and Code Review

### Before (until 29 December)

`main` was not protected. Pull requests 1 to 5 were merged by their authors, and 6 to 10 were merged together on 29 December, all without a review.
The last merge resolved conflicts wrongly and did not wait for CI: `main` had failing tests until it was restored (DEF-07).

### Action Taken

- **29 December:** every change gets its own pull request, and another member reviews it.
- **30 December, 15:45:** GitHub enforces this on `main`: one approval and three green checks. Nobody can bypass the rule.
- CI starts the application with Docker Compose and runs browser tests before a merge (pull request 15).

### Result

| Metric | Before (PR 1–10) | After (PR 14–21) |
|--------|---:|---:|
| Merged pull requests | 10 | 8 |
| Approved by another member before the merge | 0 | 7 |
| Merges after which `main` had failing tests | 1 (five PRs at once) | 0 |

Pull request 15 has a review comment but no approval; its commits came to `main` with pull request 14, before the rule was enforced.
Pull requests 11 to 13 were not merged, because they repaired code that is no longer on `main`.

**Evidence:** [pr-review-records.md](pr-review-records.md), the ruleset "Protect main" on GitHub, and the CI runs on `main`.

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

**Correction (30 December):** the row "0 defects found after policy" covers only the time until 29 December. The gap audit then found two more missing checks:
unassigned technicians and other employees could change or read a request. Both were fixed with `RequestAccessIntegrationTest` (12 tests, KAN-35 and KAN-36).

**Evidence:** `Week6RegressionTest.java`, `RequestAccessIntegrationTest.java` and the CI runs of the pull requests.
