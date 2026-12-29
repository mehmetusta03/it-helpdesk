# Evidence Index

**Project:** IT Help Desk and Service Request Workflow, Kanban
**Updated:** 29 December 2026
**Release tag for assessment:** ____ (`v1.0.0` exists but points to an old commit, see [release-steps.md](release-steps.md))
**Commit for assessment:** ____ (the last `main` commit checked for this index is `a1bce9b`; its [CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52599531603) failed)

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
| SRS | [SRS.md](../SRS.md) | Ready. Merged with pull request 8. The team still has to check it. |
| Client profile, stakeholders, product risks | SRS sections 2.1 and 9.1, [risk register](../risk-register.md) | Partial. No client has confirmed them (KAN-45). |
| Diagrams | [diagrams](../diagrams) | Partial. Some differ from the code: KAN-40. |
| Requirement changes | [change-log.md](change-log.md) | Partial. All nine changes are on `main`; requesters or approvers are missing. |
| Client meetings and feedback | Templates: [meeting](templates/client-meeting.md), [feedback](templates/client-feedback.md). [Status](../customer-feedback.md) | Missing (KAN-45) |

## Development and tests

| Evidence | Where | Status |
|---|---|---|
| TDD cycles | [Pull request 10](https://github.com/mehmetusta03/it-helpdesk/pull/10): eight cycles with separate Red and Green commits. [Team record](../tdd-cycles.md), [template](templates/tdd-cycle.md) | Partial (KAN-46). Claude wrote these cycles at Ensar's request. The tests in `da979ec` were also written with AI assistance and did not compile at first. No member has a recorded cycle of their own yet. |
| Fault injection | [Plan](../fault-injection.md), [template](templates/fault-injection.md) | Missing (KAN-46) |
| Test results and coverage | [Week 6 report](../week6-regression-report.md): 187 tests passed, 93.4% line coverage | Ready |
| Defect log | SRS section 8.6, [defect-log.md](../defect-log.md) | Partial. The two lists use different IDs and should become one. |
| Code reviews | [Review records](../pr-review-records.md), [review guide](templates/pull-request-review.md) | Missing. All ten pull requests are merged and none has a review on GitHub (KAN-44). |
| Contributions | [contributors](../contributors) | Partial. No review by any member is recorded, and the week 1 to 3 card assignments were added later, on 14 December. |

## CI, delivery and operation

| Evidence | Where | Status |
|---|---|---|
| Pipeline as code | [ci.yml](../../.github/workflows/ci.yml), [security.yml](../../.github/workflows/security.yml) | Ready |
| CI history | [GitHub Actions](https://github.com/mehmetusta03/it-helpdesk/actions), 42 CI runs, 10 failed | Ready. Runs before 16 December use old commit hashes: [map](data/rewritten-commits.csv). |
| Real failures and fixes | [flow-metrics.md](flow-metrics.md#how-long-main-stayed-red) | Ready |
| Deployment, health check, rollback | [deployment.md](../deployment.md) | Ready |
| Independent setup | [Plan](../independent-setup.md), [template](templates/independent-setup.md) | Missing (KAN-47) |
| Versioned release | [release-steps.md](release-steps.md) | Partial (KAN-52). The tag `v1.0.0` points to `cf15c6e`, which does not compile its tests and has none of pull requests 6 to 10. |

## AI assistance

The course asks teams to record AI assistance. This is what the commits on `main` and the reports show:

- Ten commits name Claude as co-author: `ae61bb1`, `23f1b4c`, `b84ca3b`, `92b6614`, `1054c3f`, `9fbcf59`, `2b31ce6`, `e676bbd`, `6b90b44`, `baeb82e`.
- `eba8bbb` names OpenAI ChatGPT. The [Week 6 report](../week6-regression-report.md) explains its use.
- Pull requests 2, 4 and 5 say that they were made with Claude Code. So do pull requests 6 to 10.
- The files in this directory were prepared with Claude Code from the data named in them. The team must check them.

Assistance that was not marked in a commit or a report cannot be listed here. Each member adds their own: ____

## Adding records

Copy a template to `docs/process/records/`, fill it in after the event really took place, and link it above. Do not backdate a record. If something is unknown, leave it blank.
