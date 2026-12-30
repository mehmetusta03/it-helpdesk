# Pull Request Review Records

**Project:** IT Help Desk and Service Request Workflow  
**Source:** GitHub, 30 December 2026, 23:00

GitHub names: mehmetusta03 (Mehmet Usta), Burakhan7 (Burakhan Gültoplar), Ensar514 (Ruhi Ensar Baştopçu), YUKSELutku (Utku Yüksel).

## Summary

| Period | Merged | Approved by another member |
|---|---:|---:|
| Pull requests 1 to 10 (until 29 December) | 10 | 0 |
| Pull requests 14 to 31 (since 30 December) | 16 | 15 |

Since 30 December, 15:45, GitHub does not allow a merge into `main` without an approval and green checks.

## Merged with a Review

| PR | Author | Title | Review |
|---|---|---|---|
| #14 | mehmetusta03 | Limit requests to the people involved (KAN-35, KAN-36) | Burakhan7 approved, YUKSELutku commented |
| #15 | mehmetusta03 | Run the application and browser tests in CI | YUKSELutku commented, no approval |
| #16 | mehmetusta03 | Registration and roles (KAN-37) | Burakhan7 approved |
| #17 | mehmetusta03 | Upgrade vulnerable dependencies (KAN-48) | Burakhan7 approved |
| #18 | Burakhan7 | Role changes in the audit log (KAN-46) | Ensar514 approved |
| #19 | mehmetusta03 | Priority change and deadline (KAN-46) | YUKSELutku approved |
| #20 | mehmetusta03 | Local time and audit order (DEF-05, DEF-06) | Burakhan7 approved |
| #21 | mehmetusta03 | Sign-in limit (KAN-49) | Burakhan7 approved |
| #22 | mehmetusta03 | English documents (KAN-40) | Burakhan7 approved |
| #23 | YUKSELutku | Reject status changes on outdated pages (KAN-46) | mehmetusta03 tested it and approved |
| #24 | mehmetusta03 | Reopening by a manager (KAN-45) | Burakhan7 tested it and approved |
| #25 | Ensar514 | SLA breach in the audit log (KAN-46) | mehmetusta03 tested it and approved |
| #28 | mehmetusta03 | Kanban measures, fault injection, client acceptance (KAN-42) | Burakhan7 approved |
| #29 | mehmetusta03, Burakhan7 | Turkish names and user guide (KAN-50) | YUKSELutku and Burakhan7 approved |
| #30 | mehmetusta03 | Setup records and rollback test (KAN-47) | YUKSELutku approved |
| #31 | mehmetusta03 | Final report (KAN-41) | YUKSELutku checked the parts about him and approved |

Pull request 15 came to `main` together with 14, whose branch contained it.

**Examples of what reviews contributed**
- **#14:** Burakhan asked whether it is intended that only a manager can move an unassigned request.
- **#18:** before the review, the record of who proposed the test cases was corrected.

**How reviews were done:** some reviewers ran the application, others read the code and the CI results. Several reviews were prepared with an AI tool.
The review of #19 states that ChatGPT performed it and that Utku did not repeat the browser test himself.

## Merged without a Review

| PR | Author | Title | Merged | Merged by |
|---|---|---|---|---|
| #1 | Burakhan7 | Feature/kan 23 profile | 16 Dec | author |
| #2 | Ensar514 | Flyway migrations | 17 Dec | author |
| #3 | Burakhan7 | Week 5 UI and accessibility | 25 Dec | author |
| #4 | Ensar514 | Final SRS v1.0 (KAN-32) | 28 Dec | author |
| #5 | Ensar514 | Deployment guide | 28 Dec | author |
| #6 | Burakhan7 | Week 6 UI polish and user guide | 29 Dec | mehmetusta03 |
| #7 | Ensar514 | Kanban flow measures (KAN-42) | 29 Dec | mehmetusta03 |
| #8 | Ensar514 | English documentation and SRS (KAN-40) | 29 Dec | mehmetusta03 |
| #9 | Ensar514 | English final report (KAN-41) | 29 Dec | mehmetusta03 |
| #10 | Ensar514 | Workflow rules and access control (KAN-33 to KAN-38) | 29 Dec | mehmetusta03 |

Pull requests 6 to 10 were merged together on 29 December and left `main` with failing tests. Their content was taken back with commit `9ed1ee9` (DEF-07).
Parts of it were built again in the pull requests above.

## Not Merged

| PR | Author | Title | Reason |
|---|---|---|---|
| #11 | Ensar514 | Correct SRS statements after the merge | Describes code that is no longer on `main` |
| #12 | Ensar514 | Update evidence index and release steps | Same reason |
| #13 | Ensar514 | Repair the build after the merges | `main` was restored instead |
| #26 | mehmetusta03 | Fault injection check | Contained a deliberate fault ([fault-injection.md](fault-injection.md)) |
| #27 | Ensar514 | Ensar's hour estimates | The commit came with pull request 28 instead |
