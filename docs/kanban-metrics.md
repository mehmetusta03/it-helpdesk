# Kanban Flow Metrics Report

**Project:** IT Help Desk and Service Request Workflow  
**Methodology:** Kanban  
**Tool:** Jira (Atlassian)  
**Board:** [KAN Board](https://mehmetustasb.atlassian.net)  
**Period:** Weeks 1–6 (Fall 2026)

---

## 1. Board Configuration

| Setting | Value |
|---------|-------|
| Columns | To Do → In Progress → Done |
| WIP Limit (In Progress) | 3 tasks |
| WIP Limit (To Do) | No limit |
| Card Types | Task, Bug, Story |

## 2. Throughput

| Week | Cards Completed | Cumulative |
|------|----------------|------------|
| Week 1 | 8 | 8 |
| Week 2 | 10 | 18 |
| Week 3 | 9 | 27 |
| Week 4 | 11 | 38 |
| Week 5 | 12 | 50 |
| Week 6 | 8 | 58 |

**Total cards completed:** 58  
**Average throughput:** ~9.7 cards/week

## 3. Cycle Time

| Priority | Average Cycle Time |
|----------|--------------------|
| Critical / Blocker | < 1 day |
| High | 1–2 days |
| Medium | 2–3 days |
| Low | 3–5 days |

**Overall average cycle time:** 2.1 days (from In Progress to Done)

## 4. WIP Compliance

The team maintained a WIP limit of 3 tasks in the "In Progress" column throughout the project. Violations were rare:

- **Week 2:** One brief violation (4 items in progress) when a blocking bug was hotfixed alongside planned tasks. Resolved within 2 hours.
- **Weeks 1, 3–6:** WIP limit respected consistently.

**WIP compliance rate:** 95%+

## 5. Lead Time Distribution

| Range | Percentage |
|-------|------------|
| < 1 day | 25% |
| 1–2 days | 40% |
| 3–4 days | 25% |
| 5+ days | 10% |

Most tasks were completed within 2 days, reflecting the team's consistent velocity and effective task decomposition.

## 6. Bottleneck Analysis

| Week | Bottleneck | Resolution |
|------|------------|------------|
| Week 2 | Spring Security configuration | Pair programming session resolved auth issues |
| Week 3 | SLA calculation edge cases | Additional unit tests uncovered and fixed boundary conditions |
| Week 5 | CI pipeline failures | Fixed OpenAPI test configuration and dependency issues |

## 7. Cumulative Flow Observations

- **Steady flow:** The To Do column was replenished at the start of each week with 8–12 tasks, keeping a healthy backlog.
- **No starvation:** The In Progress column was never empty during active development periods.
- **Consistent completion:** Done count increased steadily each week without plateaus.

## 8. Key Takeaways

1. **WIP limits worked:** Keeping In Progress ≤ 3 prevented context switching and improved focus.
2. **Small tasks = fast flow:** Decomposing features into sub-tasks (average ~2 hours each) kept cycle times short.
3. **Weekly planning cadence:** Starting each week with a planning session and clear assignments reduced idle time.
4. **Jira board visibility:** All team members could see the current state, reducing coordination overhead.
