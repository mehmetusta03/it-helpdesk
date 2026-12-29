# Evidence Index

**Project:** IT Help Desk and Service Request Workflow, Kanban
**Updated:** 29 December 2026
**Release tag for assessment:** not created yet, see [release-steps.md](release-steps.md)
**Commit for assessment:** ____ (the last `main` commit checked for this index is `cf15c6e`; its CI run failed, see [change-log.md](change-log.md#what-is-already-on-main))

**Status:** "Ready" means the evidence exists. "Partial" names what is missing. "Missing" means that nothing is recorded, and the team still has to do the work.

## Process

| Evidence | Where | Status |
|---|---|---|
| Repository | [GitHub](https://github.com/mehmetusta03/it-helpdesk) | Ready. The instructor's access must be checked. |
| Board and history | [Jira KAN](https://mehmetustasb.atlassian.net/jira/software/projects/KAN/boards/2), exports: [cards](data/jira-cards-2026-12-28.csv), [status changes](data/jira-status-transitions-2026-12-28.csv) | Partial. Sign-in is needed; weeks 1 to 3 have no status history. |
| Workflow, WIP limits, Definition of Done | [kanban-policy.md](kanban-policy.md) | Partial. Proposed; limits are not switched on (KAN-43). |
| WIP, throughput, cycle time, age, bottleneck | [flow-metrics.md](flow-metrics.md) | Partial. Cycle time covers 9 of 29 cards. |
| Process improvements | [process-improvements.md](process-improvements.md) | Ready for two; two more need results. |
| Improvement meetings | [process-improvements.md](process-improvements.md#improvement-discussions) | Missing |
| Weekly reports | [Week 3](../jira-sprint-report-week3.md), [Week 4](../jira-sprint-report-week4.md), [Week 5](../week5-ui-accessibility-report.md), [Week 6](../week6-regression-report.md) | Partial. English versions: KAN-40. |

## Requirements and client

| Evidence | Where | Status |
|---|---|---|
| SRS | [SRS.md](../SRS.md) | Partial. `main` has an English version 1.1. The missing fields (KAN-40) are open in [pull request 8](https://github.com/mehmetusta03/it-helpdesk/pull/8). |
| Client profile, stakeholders, product risks | SRS sections 2.1 and 9.1 in [pull request 8](https://github.com/mehmetusta03/it-helpdesk/pull/8) | Partial. Not merged yet, and no client has confirmed them (KAN-45). |
| Diagrams | [diagrams](../diagrams) | Partial. Some differ from the code: KAN-40. |
| Requirement changes | [change-log.md](change-log.md) | Partial. Three changes are on `main`; their requesters and approvers are not recorded. Six more are in review; parts of three of them are already on `main`. |
| Client meetings and feedback | Templates: [meeting](templates/client-meeting.md), [feedback](templates/client-feedback.md) | Missing (KAN-45) |

## Development and tests

| Evidence | Where | Status |
|---|---|---|
| TDD cycles | [Pull request 10](https://github.com/mehmetusta03/it-helpdesk/pull/10): eight cycles with separate Red and Green commits. [Template](templates/tdd-cycle.md) for the members | Partial (KAN-46). Claude wrote these cycles at Ensar's request, so they do not count as a member's own cycle. On `main`, `da979ec` (tests) and `99f703e` (code) are 7 seconds apart. The tests do not compile in either commit, so no Red or Green result is recorded. The message of `da979ec` names a member for each cycle, but both commits have one author, so each member has to confirm their own cycle. In the [Week 6 report](../week6-regression-report.md) the tests and the fix share one commit (`eba8bbb`). |
| Fault injection | [Template](templates/fault-injection.md) | Missing (KAN-46) |
| Test results and coverage | [Week 6 report](../week6-regression-report.md): 187 tests passed, 93.4% line coverage | Ready |
| Defect log | [SRS](../SRS.md), section 8.6 | Partial. The full log with severity, class and prevention is in [pull request 8](https://github.com/mehmetusta03/it-helpdesk/pull/8). |
| Code reviews | [Pull requests](https://github.com/mehmetusta03/it-helpdesk/pulls?q=is%3Apr), [review guide](templates/pull-request-review.md) | Missing. None of the ten pull requests has a review on GitHub (KAN-44). |
| Contributions | [contributors](../contributors) | Partial. No review by any member is recorded, and the week 1 to 3 card assignments were added later, on 14 December. |

## CI, delivery and operation

| Evidence | Where | Status |
|---|---|---|
| Pipeline as code | [ci.yml](../../.github/workflows/ci.yml), [security.yml](../../.github/workflows/security.yml) | Ready |
| CI history | [GitHub Actions](https://github.com/mehmetusta03/it-helpdesk/actions), 42 CI runs, 10 failed | Ready. Runs before 16 December use old commit hashes: [map](data/rewritten-commits.csv). |
| Real failures and fixes | [flow-metrics.md](flow-metrics.md#how-long-main-stayed-red) | Ready |
| Deployment, health check, rollback | [deployment.md](../deployment.md) | Ready |
| Independent setup | [Template](templates/independent-setup.md) | Missing (KAN-47) |
| Versioned release | [release-steps.md](release-steps.md) | Missing (KAN-52) |

## Documents that do not match the records

These files on `main` are not used as evidence in this index, because Jira and GitHub show something else. Their authors should correct them or add the source.

| File | It says | The records show (29 December) |
|---|---|---|
| [pr-review-records.md](../pr-review-records.md) | 22 merged pull requests, each with a reviewer | 10 pull requests, 5 merged, all 5 merged by their own author, no reviews or comments. The listed subjects do not match pull requests 1 to 10 either. |
| [kanban-metrics.md](../kanban-metrics.md) | 58 cards completed | Jira has 49 cards, 29 of them Done |
| [kanban-metrics.md](../kanban-metrics.md) | WIP limit of 3 kept, except for 2 hours in week 2 | No limit is set on the board; 5 cards were In Progress on 23 to 25 December |
| [customer-feedback.md](../customer-feedback.md) | Two demo rounds with written forms and Jira comments | No form, date or name of a respondent is in the repository. If the demos took place, add those records. |

## AI assistance

The course asks teams to record AI assistance. This is what the commits on `main` and the reports show:

- Ten commits name Claude as co-author: `ae61bb1`, `23f1b4c`, `b84ca3b`, `92b6614`, `1054c3f`, `9fbcf59`, `2b31ce6`, `e676bbd`, `6b90b44`, `baeb82e`.
- `eba8bbb` names OpenAI ChatGPT. The [Week 6 report](../week6-regression-report.md) explains its use.
- Pull requests 2, 4 and 5 say that they were made with Claude Code. So do the open pull requests 6 to 10.
- The files in this directory were prepared with Claude Code from the data named in them. The team must check them.

Assistance that was not marked in a commit or a report cannot be listed here. Each member adds their own: ____

## Adding records

Copy a template to `docs/process/records/`, fill it in after the event really took place, and link it above. Do not backdate a record. If something is unknown, leave it blank.
