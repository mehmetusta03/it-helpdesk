# TDD Cycles — Red-Green-Refactor Evidence

**Project:** IT Help Desk and Service Request Workflow  
**Status:** Partially complete — individual member cycles needed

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
| 5 | `RateLimiterTest.java` | API rate limiting enforced (429) | Red: `da979ec`, Green: `99f703e` |

### Limitations:

- All five cycles share the same two commits — Red and Green phases were not committed separately per cycle.
- Written with AI assistance, not individually by team members.
- The initial Red commit (`da979ec`) did not compile due to the import error.
- The requirement that **each team member must have at least one TDD cycle** is not yet satisfied.

---

## Required: Individual TDD Cycles

Each team member must complete at least one TDD cycle with proper Red → Green → Refactor commits on a separate branch with PR review.

| # | Assigned To | Business Rule | Status |
|---|-------------|--------------|--------|
| 1 | Mehmet Usta | Priority change should update SLA deadline | Not started |
| 2 | Utku Yüksel | Optimistic locking — concurrent edits rejected | Not started |
| 3 | Ruhi Ensar Baştopçu | Login attempts count toward rate limit | Not started |
| 4 | Burakhan Gültoplar | Role change recorded in audit log with actor | Not started |
| 5 | Mehmet / Utku | SLA breach audit entry written exactly once | Not started |

### Process for each cycle:

1. Create branch: `feature/kan-xx-short-name`
2. Write failing test — must compile but fail for the correct reason
3. Commit Red phase, record test output
4. Implement minimum code to pass
5. Commit Green phase
6. Refactor if needed, or document why not
7. Open PR, reviewed by a different team member
