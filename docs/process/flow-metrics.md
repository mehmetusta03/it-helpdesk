# Kanban Flow Measures

**Data read:** 28 December 2026, from the Jira board KAN, the Git history and GitHub Actions. All times are Europe/Istanbul.
**Scope:** the team's own work (KAN-4 to KAN-32). The report page in the application measures support requests, not the team.
**Recalculate:** `python3 docs/process/data/flow_metrics.py`

## Summary

| Measure | Result | Based on |
|---|---|---|
| Cycle time | median 2.0 days, mean 3.1 days, range 1.9 to 7.1 days | 9 of 29 cards |
| Throughput | 13 recorded completions: 2, 7 and 4 in the weeks starting 14, 21 and 28 December | 13 of 29 cards |
| Work in progress | average 2.5 cards, highest 5 | 14 to 25 December |
| Highest work item age | 7.1 days (KAN-21 and KAN-23, just before they were closed) | 9 of 29 cards |
| Main bottleneck | finished work waiting for its card to be closed: 89% of the measured cycle time | 9 of 29 cards |

These numbers describe how cards moved on the board. They do not measure effort, and they are too few to forecast future work.

## Limits of the data

1. **Weeks 1 to 3 cannot be measured.** All 29 cards were imported on 9 December at 15:14. The 16 cards of weeks 1 to 3 have no status change in their history.
2. **Week 6 cycle time cannot be measured.** KAN-29, KAN-30, KAN-31 and KAN-32 went from To Do straight to Done.
3. **Cards were moved in batches.** For example, five cards entered In Progress within about 80 seconds on 23 December and left within 9 seconds on 25 December. The times show when someone updated the board, not when the work started or ended.
4. **In Review was never used**, so review time is unknown.
5. **Lead time is not reported.** The creation date is the import date, not the date the work was requested.
6. **The history of `main` was rewritten** by a force push on 16 December at 14:00. The first 16 commits have new hashes, and some author fields differ. The first 12 CI runs point to the old hashes; [rewritten-commits.csv](data/rewritten-commits.csv) maps them to the current ones.

No date, status or assignee was changed to improve these numbers.

## Cycle time

**Starts** when a card first enters In Progress. **Ends** when it last enters Done. Weekends and nights are included.

| Card | Work | In Progress | Done | Cycle time (days) |
|---|---|---|---|---:|
| KAN-20 | In-app notifications | 14 Dec 15:48 | 16 Dec 13:44 | 1.9 |
| KAN-22 | Comments and internal notes | 14 Dec 15:49 | 16 Dec 13:44 | 1.9 |
| KAN-21 | Email notifications | 16 Dec 13:46 | 23 Dec 16:35 | 7.1 |
| KAN-23 | User profile | 16 Dec 13:45 | 23 Dec 16:35 | 7.1 |
| KAN-24 | Pagination and caching | 23 Dec 17:15 | 25 Dec 17:40 | 2.0 |
| KAN-25 | Security hardening | 23 Dec 17:16 | 25 Dec 17:40 | 2.0 |
| KAN-26 | Integration tests | 23 Dec 17:16 | 25 Dec 17:40 | 2.0 |
| KAN-27 | API documentation | 23 Dec 17:15 | 25 Dec 17:40 | 2.0 |
| KAN-28 | Code coverage target | 23 Dec 17:16 | 25 Dec 17:40 | 2.0 |

KAN-24 is Done, but caching was not delivered. KAN-39 records the missing part.

## Throughput

| Day | Cards moved to Done | Cards |
|---|---:|---|
| 16 December | 2 | KAN-20, KAN-22 |
| 23 December | 2 | KAN-21, KAN-23 |
| 25 December | 5 | KAN-24 to KAN-28 |
| 28 December | 4 | KAN-29 to KAN-32 |

The other 16 cards are Done, but the date of completion is not recorded.

## Work in progress

| Period | Cards in In Progress |
|---|---:|
| 14 Dec 15:49 to 16 Dec 13:44 | 2 |
| 16 Dec 13:46 to 23 Dec 16:35 | 2 |
| 23 Dec 17:16 to 25 Dec 17:40 | **5** |
| 28 December | 0, although four cards were completed that day |

**Breach:** the setup guide plans a limit of 3 for In Progress. Five cards were in progress for 2.0 days. The limit was never switched on in Jira, so the board gave no warning. No reason was recorded at the time.

## Work item age

Age is the time since a card entered In Progress, for cards not yet Done. The highest values at the end of a day were:

| Date | Oldest cards | Age (days) |
|---|---|---:|
| 15 December | KAN-20, KAN-22 | 1.3 |
| 18 December | KAN-21, KAN-23 | 2.4 |
| 20 December | KAN-21, KAN-23 | 4.4 |
| 22 December | KAN-21, KAN-23 | 6.4 |
| 24 December | KAN-24 to KAN-28 | 1.3 |

When the data was read, every one of the 29 cards was Done, so their current age is zero.

## Bottleneck: finished work waited for the board

This table compares the time when the code reached `main` with the time when the card reached Done.

| Card | Code on `main` | Card Done | Wait (days) |
|---|---|---|---:|
| KAN-20, KAN-22 | 14 Dec 15:42 | 16 Dec 13:44 | 1.9 |
| KAN-21 | 16 Dec 14:04 | 23 Dec 16:35 | 7.1 |
| KAN-23 | 16 Dec 22:59 | 23 Dec 16:35 | 6.7 |
| KAN-24 (pagination only), KAN-25 | 23 Dec 16:39 | 25 Dec 17:40 | 2.0 |
| KAN-27 | 23 Dec 21:35 | 25 Dec 17:40 | 1.8 |
| KAN-26, KAN-28 | 24 Dec 21:58 | 25 Dec 17:40 | 0.8 |

For KAN-20, KAN-22, KAN-24 and KAN-25 the code was on `main` even before the card entered In Progress.

**What was done:** the [Week 4 report](../jira-sprint-report-week4.md) of 17 December noted that KAN-21 and KAN-23 were merged but still open, and asked their owners to act. The cards were closed on 23 December. The Week 5 cards then waited 0.8 to 2.0 days. This is a shorter wait, but the data cannot show that the note caused it.

**What is still wrong:** on 28 December cards were closed too early instead of too late.

- KAN-29 was closed at 15:20 while the CI run for that change was failing. The fix reached `main` at 15:28.
- KAN-31 was closed while pull request 6, which holds part of the Week 6 work, was still open.

**Next action:** KAN-43 turns on the WIP limits and requires cards to move with the work.

## Review is not visible as a step

All five merged pull requests were merged by the person who opened them. None has a review or a comment.

| Pull request | Opened to merged |
|---|---:|
| 1 | 56 seconds |
| 2 | 2 min 53 s |
| 3 | 9 seconds |
| 4 | 12 min 15 s |
| 5 | 4 min 19 s |

So review was not slow; it did not happen. KAN-44 covers this.

## How long `main` stayed red

| First failing run | Next green run | Duration | Cause |
|---|---|---:|---|
| [9 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/48296265354) | [10 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/48498765604) | 19.9 h | The report service changed a read-only list |
| [14 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/49288810753) | [16 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/49779576834) | 46.2 h | A test did not load the new notification service |
| [23 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/51346216328) | [24 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/51586087958) | 22.9 h | Tests used an account that was not in the test database |
| [28 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52293518980) | [28 Dec](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52295097620) | 9.6 min | The error handler redirected unknown pages instead of returning 404 |

Durations run from the start of the first failing run to the start of the next green one. In total, 10 of the 42 CI runs up to 28 December failed.
