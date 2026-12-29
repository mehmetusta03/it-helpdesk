# Jira Sprint Report — Week 4 (16 - 22 December 2026)

**Project:** IT Help Desk (Jira key: KAN)
**Board:** https://mehmetustasb.atlassian.net
**Report date:** 17 December 2026 (board status as of the 21:22 screenshots)
**Prepared by:** Ruhi Ensar Baştopçu (Jira tracking and reporting)

> This report was prepared from two Jira board screenshots and the `main` branch git history.
> Not all cards in the Done column are visible in the screenshots; cards not visible are noted below.
> Data not available from Jira (per-card time, velocity, burndown) is not included in this report.

---

## 1. Board Summary

| Column | Card count |
|---|---|
| To Do | 9 |
| In Progress | 2 |
| In Review | 0 |
| Done | 18 |
| **Total** | **29** |

- **Completion rate:** 18 / 29 cards, approximately **62%** (55% at the end of Week 3).
- **WIP:** 2 cards in the In Progress column (KAN-23, KAN-21), In Review is empty.
- All 9 cards in To Do belong to Week 5 and Week 6.

## 2. Week 4 Cards

| Card | Title | Assignee | Board status | Git status (`main`) |
|---|---|---|---|---|
| KAN-20 | In-app notification system | MU | Done (*) | Merged (14 December, `dfda6c0`) |
| KAN-21 | Email notification integration | UY | In Progress | Merged (16 December, `5da89c5` and follow-ups) |
| KAN-22 | Comment/note system | MU (*) | Done | Merged (14 December, `dfda6c0`) |
| KAN-23 | User profile management | BG | In Progress | Merged (16 December, PR #1) |

(*) KAN-20 card is not visible in the Done column screenshot. Out of the total 29 cards, 9 are in To Do (all Weeks 5-6),
2 are In Progress, so of the 18 cards in Done, 16 are from Weeks 1-3 and the remaining 2 are KAN-20 and KAN-22.
KAN-22 card is partially visible at the bottom of the screenshot; the card number and assignee are not fully readable,
so they are taken from the `docs/contributors/mehmet-usta.md` file.

**Week 4 result (by board):** 2 out of 4 cards Done, 2 In Progress. According to git history,
all 4 cards' code is in the `main` branch.

### Work Merged in Week 4
- **KAN-20 / KAN-22** (Mehmet Usta, `dfda6c0`): In-app notifications and comment/internal note system.
- **KAN-21** (Utku Yüksel, 16 December): Technician notifications for SLA transitions and escalations,
  user email preference management, Spring Mail sending after transaction commit,
  related tests and SMTP setup documentation.
- **KAN-23** (Burakhan Gültoplar, PR #1): Profile page, password change, email notification preference and tests.

## 3. DevOps and Documentation (Ruhi Ensar Baştopçu, 17 December)

These tasks do not have separate Jira cards (they are not among the 29 cards on the board).

| Commit | Work |
|---|---|
| `daa5f2d` | Flyway migrations: V1 schema, V1_1 demo user seed, `ddl-auto=validate`, `data.sql` removed, tests run the same migrations on H2 |
| `988c962` | CI pipeline: test and JaCoCo coverage summary, report and JAR artifacts, Docker build check job |
| `b7e02f7` | Production compose override (`docker-compose.prod.yml`) and application healthcheck |
| `b13a1f0` | Single-command deployment scripts (`scripts/deploy.sh`, `scripts/deploy.ps1`) |
| `2b65614` | Deployment guide: scripts, production settings, mail environment variables |
| `322f5bb` | SRS v0.3: email notifications, profile and resolved findings |

## 4. Progress by Week

| Week | Card count | Done | In Progress | To Do |
|---|---|---|---|---|
| Week 1 | 6 | 6 | 0 | 0 |
| Week 2 | 5 | 5 | 0 | 0 |
| Week 3 | 5 | 5 | 0 | 0 |
| Week 4 | 4 | 2 | 2 | 0 |
| Week 5 | 5 | 0 | 0 | 5 |
| Week 6 | 4 | 0 | 0 | 4 |
| **Total** | **29** | **18** | **2** | **9** |

Weeks 1-3 rows are taken from the Week 3 report; not all of these cards are visible in these screenshots.

## 5. Test Status
- As of 17 December, there are 111 `@Test` methods under `src/test` (70 tests were passing at the end of Week 3).
- Tests were not run for this report; pass status should be verified from CI results.
- Code coverage is now reported in the CI job summary (`988c962`); the 80%+ target (KAN-28, Week 5) —
  current coverage value is not measured in this report.

## 6. Observations and Risks
1. **Board vs code mismatch:** KAN-21 and KAN-23 code has been merged to the `main` branch, but the cards
   are still In Progress. Owners (UY, BG) should move the cards to Done or note remaining work on the card.
2. **DevOps tasks have no Jira cards:** Flyway, CI improvements, and deployment scripts are not tracked
   on the board. Separate cards can be created for Week 4 if desired.
3. **Database change:** With `ddl-auto=validate`, the schema now only changes through Flyway migrations.
   From now on, anyone making entity changes must add a new migration file (V2, V3...).
4. **Weeks 5 and 6 workload:** Of the 9 remaining To Do cards, 5 belong to Week 5 (pagination, security,
   integration tests, API documentation, coverage) and 4 to Week 6.

## 7. Week 5 Plan (23 - 29 December)
Week 5 cards on the board:
- KAN-24 Pagination and caching (BG)
- KAN-25 Security hardening (CSRF, XSS, rate limiting) (MU)
- KAN-26 Integration tests (UY)
- KAN-27 API documentation (Swagger/OpenAPI) (EB)
- KAN-28 Code coverage target 80%+ (UY)
