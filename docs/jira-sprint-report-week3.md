# Jira Sprint Report — Week 3 (9 - 15 December 2026)

**Project:** IT Help Desk (Jira key: KAN)
**Board:** https://mehmetustasb.atlassian.net
**Report date:** 11 December 2026 (board status as of the 22:56 screenshot)
**Prepared by:** Ruhi Ensar Baştopçu (Jira tracking and reporting)

> This report was prepared from a Jira board screenshot and the `docs/jira-import.csv` file.
> Data not available from Jira (per-card time, velocity, burndown) is not included in this report.

---

## 1. Board Summary

| Column | Card count |
|---|---|
| To Do | 13 |
| In Progress | 0 |
| In Review | 0 |
| Done | 16 |
| **Total** | **29** |

- **Completion rate:** 16 / 29 cards, approximately **55%** (all cards from Weeks 1-3 are Done).
- **WIP:** At the time of the report, In Progress and In Review columns are empty (0 cards).
- The remaining 13 cards belong to Weeks 4, 5, and 6 and have not been started.

## 2. Week 3 Cards

| Card | Title | Type | Status |
|---|---|---|---|
| KAN-15 | AuditLog model and service | Task | Done |
| KAN-16 | ReportingService (Kanban flow metrics) | Story | Done |
| KAN-17 | EscalationService (Change Challenge) | Story | Done |
| KAN-18 | Manager reporting dashboard | Story | Done |
| KAN-19 | Week 3 tests (25 new tests) | Task | Done |

**Week 3 result:** 5 out of 5 cards completed (100%).

## 3. Progress by Week

| Week | Card count | Done | To Do |
|---|---|---|---|
| Week 1 | 6 | 6 | 0 |
| Week 2 | 5 | 5 | 0 |
| Week 3 | 5 | 5 | 0 |
| Week 4 | 4 | 0 | 4 |
| Week 5 | 5 | 0 | 5 |
| Week 6 | 4 | 0 | 4 |
| **Total** | **29** | **16** | **13** |

## 4. Test Status
- Jira card KAN-19 reports a total of 68 tests at the end of Week 3.
- Commits from December 10 (`mvn -B clean verify`) report 70 tests passing.
- Code coverage target of 80%+ (KAN-28, Week 5); current coverage is not measured in this report.

## 5. Observations and Risks
1. **Jira key:** The board key is `KAN`, but `docs/commit-schedule.md` recommends using `ITHD-`.
   The key to use in commit messages should be clarified.
2. **Card assignments:** Assigned person information is not readable in the board screenshot.
   Responsibility distribution should be verified as current in Jira (Jira fields in contributor files are still empty).
3. **Security and quality issues found during code review** are listed in the SRS draft (`docs/SRS.md`, section 7):
   role selection at registration, request detail access control, `data.sql` loading.
4. **Final weeks workload:** 4 cards (final bug fix, deployment guide, presentation, final SRS) have
   accumulated in Week 6. Drafts started this week for the deployment guide and SRS are reducing the load.

## 6. Week 4 Plan (16 - 22 December)
Planned cards:
- In-app notification system
- Email notification integration
- Comment/note system
- User profile management

On the DevOps side: CI pipeline improvements, automated deployment script, database migration management.
