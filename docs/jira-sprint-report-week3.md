# Jira Sprint Report — Week 3 (9–15 December 2026)

**Project:** IT Help Desk (Jira key: KAN)
**Board:** https://mehmetustasb.atlassian.net
**Report date:** 11 December 2026 (board state as captured at 22:56)
**Prepared by:** Ruhi Ensar Baştopçu (Jira tracking and reporting)

> This report was prepared from a screenshot of the Jira board and from `docs/jira-import.csv`.
> Data that was not taken from Jira (time per card, velocity, burndown) is not included.

---

## 1. Board Summary

| Column | Cards |
|---|---|
| To Do | 13 |
| In Progress | 0 |
| In Review | 0 |
| Done | 16 |
| **Total** | **29** |

- **Completion rate:** 16 / 29 cards, about **55%** (all Week 1–3 cards are Done).
- **WIP:** The In Progress and In Review columns were empty at the time of the report (0 cards).
- The remaining 13 cards belong to Weeks 4, 5 and 6 and have not been started.

## 2. Week 3 Cards

Card titles are translated; the cards on the board were in Turkish on the report date.

| Card | Title | Type | Status |
|---|---|---|---|
| KAN-15 | AuditLog model and service | Task | Done |
| KAN-16 | ReportingService (Kanban flow metrics) | Story | Done |
| KAN-17 | EscalationService (Change Challenge) | Story | Done |
| KAN-18 | Manager reporting dashboard | Story | Done |
| KAN-19 | Week 3 tests (25 new tests) | Task | Done |

**Week 3 result:** 5 of 5 cards completed (100%).

## 3. Progress by Week

| Week | Cards | Done | To Do |
|---|---|---|---|
| Week 1 | 6 | 6 | 0 |
| Week 2 | 5 | 5 | 0 |
| Week 3 | 5 | 5 | 0 |
| Week 4 | 4 | 0 | 4 |
| Week 5 | 5 | 0 | 5 |
| Week 6 | 4 | 0 | 4 |
| **Total** | **29** | **16** | **13** |

## 4. Test Status
- Jira card KAN-19 reports 68 tests in total at the end of Week 3.
- The commits dated 10 December (`mvn -B clean verify`) report 70 passing tests.
- The code coverage target is 80%+ (KAN-28, Week 5); current coverage was not measured for this report.

## 5. Observations and Risks
1. **Jira key:** The board key is `KAN`, but `docs/commit-schedule.md` says to use `ITHD-`.
   The team should settle which one is used in commit messages.
2. **Card assignments:** The assignee is not readable in the board screenshot. The team should check that
   responsibilities are up to date in Jira (the Jira fields in the contributor files are still empty).
3. **Security and quality findings from the code inspection** are listed in the SRS draft (`docs/SRS.md`, section 7):
   role selection at registration, access control on the request detail page, loading of `data.sql`.
4. **Load in the final weeks:** Four cards (final bug fix, deployment guide, presentation, final SRS) are
   concentrated in Week 6. The deployment guide and SRS drafts started this week reduce that load.

## 6. Week 4 Plan (16–22 December)
Planned cards:
- In-app notification system
- Email notification integration
- Comment/note system
- User profile management

On the DevOps side: CI pipeline improvements, automated deployment script, database migration management.
