# Process Improvements

Improvements 1 and 2 have a real problem, an action and evidence from before and after. Improvement 3 shows a better result, but not its cause. Improvement 4 has only started.

## 1. CI also builds the Docker image

| | |
|---|---|
| Problem | The first Dockerfile copied `mvnw` and `.mvn`, which were never in the repository. `docker compose up --build` failed on a clean clone. |
| Why it was missed | CI ran only `mvn verify`. Five runs from 26 November to 10 December were green while the image could not be built. |
| Action | `65509c6` (11 December) fixed the Dockerfile. `988c962` (17 December) added the job **Docker Image Build Check**, which runs only after the tests pass. |

| Evidence | Before the new job (26 Nov to 17 Dec) | After (17 to 28 Dec) |
|---|---|---|
| CI runs that built the image | 0 of 20 | 17 of 22 |
| Image build skipped because tests failed | not possible | 5 of 22 |
| Broken image found by | a person, 15 days later | the job, on every push. It has not found a new failure so far. |

## 2. Security scans run on every change

| | |
|---|---|
| Problem | Nothing checked the repository for secrets, vulnerable libraries or unsafe Docker settings. |
| Action | `ad38aa4` (on `main` since 23 December) added a scan with Gitleaks, CodeQL and Trivy for each push and pull request, and every Monday. |

| Evidence | Before | After (23 to 28 Dec) |
|---|---|---|
| Security scan runs | 0 | 18: 16 completed, 2 cancelled by a newer push |
| Known CRITICAL findings in libraries | unknown | 21, listed in the SRS |
| Secrets in the Git history | unchecked | none found |
| Follow-up | none | KAN-48 upgrades the libraries. Critical findings do not stop the build yet. |

## 3. Merged work is compared with the board

| | |
|---|---|
| Problem | KAN-21 and KAN-23 were on `main` but stayed In Progress. |
| Action | The [Week 4 report](../jira-sprint-report-week4.md) of 17 December compared every card with Git and asked the owners to act. |

| Evidence | Before (KAN-21, KAN-23) | After (Week 5 cards) |
|---|---|---|
| Wait from code on `main` to Done | 6.7 and 7.1 days | 0.8 to 2.0 days |

This is weak evidence. The cards were still moved in batches, KAN-20 and KAN-22 had already waited only 1.9 days, and in Week 6 two cards were closed too early. See [flow-metrics.md](flow-metrics.md).

## 4. WIP limits and real reviews (started, no result yet)

| Measure | Before (to 28 December) | After: from ____ to ____ |
|---|---|---|
| Highest number of cards in In Progress | 5, planned limit 3 | |
| Cards that passed through In Review | 0 of 29 | |
| Merged pull requests with a review from another member | 0 of 5 | |
| Cards that went from To Do straight to Done | 4 of 13 recorded completions | |
| Median cycle time | 2.0 days (9 cards) | |

Cards: KAN-43 and KAN-44. Fill in the last column before the release, with the same script and a new export from Jira.

## Improvement discussions

No team improvement meeting is recorded so far. Add only meetings that take place.

| Date | Participants | What we looked at | Decision | Owner and card | Result checked on |
|---|---|---|---|---|---|
| | | | | | |
