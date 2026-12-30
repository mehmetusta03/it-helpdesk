# Kanban Flow Measures

**Data:** Jira history, GitHub pull requests and CI runs, read on 30 December 2026 at 20:55. Times are local (UTC+3).  
**Scope:** the team's own work, KAN-4 to KAN-52. The report page in the application measures support requests, not the team.  
**Calculate again:** `python3 docs/data/flow_metrics.py`

## Summary

The WIP limits have been on since 30 December, 14:15.

| Measure | KAN-4 to KAN-32 (before) | KAN-33 to KAN-52 |
|---|---|---|
| Cards done | 29 of 29 | 11 of 20 |
| Cycle time, median | 2.0 days (9 cards) | 25 minutes (5 cards), see limit 3 |
| Lead time, median | not known | 1.6 days (11 cards) |
| Highest number in progress | **5** | 3 |
| Highest number in review | 0, column not used | **8** before the limits, 2 after |
| Wait from work on `main` to Done, median | **46 hours** (9 cards) | 6.6 hours before the limits (4 cards), 4 minutes or less after (2 cards) |

**Main finding:** the work did not wait for people, it waited for the board. Finished work stayed open for almost two days. Since 30 December cards follow the work much more closely, but this covers only one day and few cards.

## Limits of the Data

1. **Weeks 1 to 3 cannot be measured.** All cards were imported on 9 December, and 16 of them have no recorded status change.
2. **Cards were moved in batches.** On 23 December five cards entered In Progress within two minutes and left together two days later. The times show when the board was updated, not when the work was done.
3. **The new cycle times are not reliable.** KAN-38 and KAN-39 were decisions. Their cards went through all columns in one minute, after the documents were merged. KAN-33 to KAN-37 and KAN-48 never entered In Progress.
4. **The new cards are small.** They cover one to two days before the deadline and cannot be compared directly with the features of weeks 4 and 5.
5. Most of these cards were worked on with AI tools, and Claude moved many of them for Mehmet. The times do not measure anyone's effort.

## Cycle Time

From the first time in In Progress to Done, nights and weekends included.

| Cards | In Progress | Done | Days |
|---|---|---|---:|
| KAN-20, KAN-22 | 14 Dec 15:48 | 16 Dec 13:44 | 1.9 |
| KAN-21, KAN-23 | 16 Dec 13:45 | 23 Dec 16:35 | 7.1 |
| KAN-24 to KAN-28 | 23 Dec 17:15 | 25 Dec 17:40 | 2.0 |
| KAN-40 | 29 Dec 00:26 | 30 Dec 19:25 | 1.8 |
| KAN-44 | 30 Dec 15:45 | 30 Dec 19:26 | 0.15 |
| KAN-49 | 30 Dec 16:57 | 30 Dec 17:22 | 0.02 |
| KAN-38, KAN-39 | 30 Dec 19:26 | 30 Dec 19:26 | 0 |

## Throughput

| Day | Cards done |
|---|---:|
| 16 December | 2 |
| 23 December | 2 |
| 25 December | 5 |
| 28 December | 4 |
| 30 December | 11 |

16 older cards are Done without a recorded date. Five of the 11 cards of 30 December (KAN-33 to KAN-37) were finished earlier and closed together on that day.

## Work in Progress

| Period | Highest in In Progress (limit 3) | Highest in In Review (limit 2) |
|---|---:|---:|
| 14 to 23 December | 2 | 0 |
| 23 to 25 December | **5** | 0 |
| 29 December to 30 December, 13:57 | 1 | **8** |
| Since 30 December, 14:15 | 3 | 2 |

**One short breach after the limits:** at 17:03 on 30 December KAN-49 went to In Review and KAN-46 came back to In Progress in the same minute. One of the two columns was one card over its limit for that moment.

**Open cards on 30 December, 20:54:** KAN-42 (first started 1.9 days ago, was back in To Do in between), KAN-43 (0.3 days, in review), KAN-46 (0.3 days), KAN-45 (0.1 days).

## Bottleneck 1: Finished Work Waited for the Board

| Cards | Work on `main` | Card Done | Wait |
|---|---|---|---:|
| KAN-20, KAN-22 | 14 Dec 15:42 | 16 Dec 13:44 | 46 h |
| KAN-21 | 16 Dec 14:04 | 23 Dec 16:35 | 171 h |
| KAN-23 | 16 Dec 22:59 | 23 Dec 16:35 | 162 h |
| KAN-24 (without caching), KAN-25 | 23 Dec 16:39 | 25 Dec 17:40 | 49 h |
| KAN-27 | 23 Dec 21:35 | 25 Dec 17:40 | 44 h |
| KAN-26, KAN-28 | 24 Dec 21:58 | 25 Dec 17:40 | 20 h |
| KAN-35, KAN-36 | 30 Dec 01:21 | 30 Dec 13:57 | 13 h |
| KAN-37 | 30 Dec 13:25 | 30 Dec 13:57 | 32 min |
| KAN-48 | 30 Dec 13:47 | 30 Dec 14:00 | 13 min |
| KAN-49 | 30 Dec 17:21 | 30 Dec 17:22 | 1 min |
| KAN-40 | 30 Dec 19:21 | 30 Dec 19:25 | 4 min |

**Action:** WIP limits and the rule to move cards with the work (KAN-43, [kanban-policy.md](kanban-policy.md)). **Result:** the wait fell from days to minutes.
Two cards on one day are not enough to say that this will last.

## Bottleneck 2: Review

Pull requests 1 to 5 were merged by their authors 9 seconds to 12 minutes after they were opened, and 6 to 10 were merged together. Review was not slow; it did not happen.

Since 30 December a review is required. Time from "ready for review" to the approval:

| Pull request | 14 | 16 | 17 | 18 | 19 | 20 | 21 | 22 | 23 | 24 | 25 |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| Minutes | 32 | 712 | 6 | 19 | 17 | 14 | 18 | 31 | 38 | 52 | 37 |

The median is 31 minutes. Pull request 16 waited overnight. Pull request 15 was not approved.

## How Long `main` Was Red

| First failing run | Next green run | Duration | Cause |
|---|---|---:|---|
| 9 Dec 14:55 | 10 Dec 10:48 | 19.9 h | The report service changed a read-only list |
| 14 Dec 15:42 | 16 Dec 13:52 | 46.2 h | A test did not load the new notification service |
| 23 Dec 16:39 | 24 Dec 15:34 | 22.9 h | Tests used an account that was not in the test database |
| 28 Dec 15:19 | 28 Dec 15:29 | 10 min | The error handler redirected unknown pages instead of returning 404 |
| 29 Dec 11:58 | 29 Dec 22:07 | 10.1 h | New tests were pushed straight to `main`; first they did not compile, then older tests failed |
| 29 Dec 22:44 | 29 Dec 22:57 | 12 min | Five pull requests merged without waiting for CI (DEF-07) |

18 of the 55 finished CI runs on `main` failed. None of them came after 29 December, 22:57.
