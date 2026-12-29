# Jira Sprint Report — Week 4 (16–22 December 2026)

**Project:** IT Help Desk (Jira key: KAN)
**Board:** https://mehmetustasb.atlassian.net
**Report date:** 17 December 2026 (board state as captured at 21:22)
**Prepared by:** Ruhi Ensar Baştopçu (Jira tracking and reporting)

> This report was prepared from two screenshots of the Jira board and from the git history of the `main` branch.
> Not all cards in the Done column are visible in the screenshots; the cards that are not visible are noted below.
> Data that was not taken from Jira (time per card, velocity, burndown) is not included.

---

## 1. Board Summary

| Column | Cards |
|---|---|
| To Do | 9 |
| In Progress | 2 |
| In Review | 0 |
| Done | 18 |
| **Total** | **29** |

- **Completion rate:** 18 / 29 cards, about **62%** (55% at the end of Week 3).
- **WIP:** 2 cards in the In Progress column (KAN-23, KAN-21); In Review is empty.
- All 9 cards in the To Do column belong to Weeks 5 and 6.

## 2. Week 4 Cards

Card titles are translated; the cards on the board were in Turkish on the report date.

| Card | Title | Assignee | Board status | Git status (`main`) |
|---|---|---|---|---|
| KAN-20 | In-app notification system | MU | Done (*) | Merged (14 December, `dfda6c0`) |
| KAN-21 | Email notification integration | UY | In Progress | Merged (16 December, `5da89c5` and following) |
| KAN-22 | Comment/note system | MU (*) | Done | Merged (14 December, `dfda6c0`) |
| KAN-23 | User profile management | BG | In Progress | Merged (16 December, PR #1) |

(*) Card KAN-20 is not visible in the Done column of the screenshot. Of the 29 cards, 9 are in To Do (all Weeks 5–6)
and 2 are In Progress, so 16 of the 18 cards in Done are the Week 1–3 cards and the other 2 are KAN-20 and KAN-22.
Card KAN-22 is partly visible at the bottom of the screenshot; its number and assignee are not fully readable, so
both were taken from `docs/contributors/mehmet-usta.md`.

**Week 4 result (according to the board):** 2 of 4 cards Done, 2 In Progress. According to the git history, the code
of all 4 cards is on the `main` branch.

### Work merged in Week 4
- **KAN-20 / KAN-22** (Mehmet Usta, `dfda6c0`): In-app notifications and the comment/internal note system.
- **KAN-21** (Utku Yüksel, 16 December): Technician notifications for SLA transitions and escalations,
  user control over the email preference, Spring Mail delivery after transaction commit,
  the related tests, and SMTP setup documentation.
- **KAN-23** (Burakhan Gültoplar, PR #1): Profile page, password change, email notification preference and their tests.

## 3. DevOps and Documentation (Ruhi Ensar Baştopçu, 17 December)

This work has no separate cards in Jira (it is not among the 29 cards on the board).

| Commit | Work |
|---|---|
| `daa5f2d` | Flyway migrations: V1 schema, V1_1 demo user seed, `ddl-auto=validate`, `data.sql` removed, tests run the same migrations on H2 |
| `988c962` | CI pipeline: test and JaCoCo coverage summary, report and JAR artifacts, Docker build check job |
| `b7e02f7` | Production compose override (`docker-compose.prod.yml`) and application health check |
| `b13a1f0` | One-command deployment scripts (`scripts/deploy.sh`, `scripts/deploy.ps1`) |
| `2b65614` | Deployment guide: scripts, production settings, mail environment variables |
| `322f5bb` | SRS v0.3: email notifications, profile and resolved findings |

## 4. Progress by Week

| Week | Cards | Done | In Progress | To Do |
|---|---|---|---|---|
| Week 1 | 6 | 6 | 0 | 0 |
| Week 2 | 5 | 5 | 0 | 0 |
| Week 3 | 5 | 5 | 0 | 0 |
| Week 4 | 4 | 2 | 2 | 0 |
| Week 5 | 5 | 0 | 0 | 5 |
| Week 6 | 4 | 0 | 0 | 4 |
| **Total** | **29** | **18** | **2** | **9** |

The Week 1–3 rows are taken from the Week 3 report; not all of those cards are visible in these screenshots.

## 5. Test Status
- As of 17 December there are 111 `@Test` methods under `src/test` (70 tests passed at the end of Week 3).
- The tests were not run for this report; their pass status should be checked in the CI results.
- Code coverage is now reported in the CI job summary (`988c962`). The current value was not measured in this report
  for the 80%+ target (KAN-28, Week 5).

## 6. Observations and Risks
1. **Mismatch between board and code:** The code for KAN-21 and KAN-23 is merged into `main`, but the cards are
   still In Progress. Their owners (UY, BG) should move them to Done or state the remaining work on the card.
2. **DevOps work has no Jira cards:** Flyway, the CI improvements and the deployment scripts are not tracked on the
   board. Separate cards can be opened for Week 4 if the team wants them.
3. **Database change:** With `ddl-auto=validate`, the schema now changes only through Flyway migrations.
   From now on, anyone who changes an entity must add a new migration file (V2, V3 ...).
4. **Load in Weeks 5 and 6:** Of the 9 cards left in To Do, 5 belong to Week 5 (pagination, security, integration
   tests, API documentation, coverage) and 4 to Week 6.

## 7. Week 5 Plan (23–29 December)
Week 5 cards on the board:
- KAN-24 Pagination and caching (BG)
- KAN-25 Security hardening (CSRF, XSS, rate limiting) (MU)
- KAN-26 Integration tests (UY)
- KAN-27 API documentation (Swagger/OpenAPI) (EB)
- KAN-28 Code coverage target 80%+ (UY)
