# Requirement Change Log

This log covers changes to requirements after the first version of a rule was in the code. The SRS has its own version history.

**How to read it:** "Not recorded" means that no document, card or commit gives the answer. The team fills it in only if someone really knows it. No client approval is recorded for any change so far.

## Overview

| ID | Change | Requirements | Date | Changes an implemented rule | Status |
|---|---|---|---|---|---|
| CR-01 | Priority rises when the SLA is at risk or breached | FR-50 to FR-56, FR-93 | 9 Dec 2026 | Yes | Implemented |
| CR-02 | Users can switch email notifications off | FR-110, FR-121, FR-123 | 16 Dec 2026 | Yes | Implemented |
| CR-03 | Only the recipient can mark or delete a notification | FR-94 | 28 Dec 2026 | Yes | Implemented |
| CR-04 | Limit on reopening a request | FR-28 | 28 Dec 2026 | Yes | Partly on `main`, rest in review, KAN-33 |
| CR-05 | Resolution note required before RESOLVED | FR-14, FR-27 | 28 Dec 2026 | Yes | Partly on `main`, rest in review, KAN-34 |
| CR-06 | Status changes only by the people involved | FR-25, FR-26 | 28 Dec 2026 | Yes | In review, KAN-35 |
| CR-07 | Request details only for the requester and staff | FR-12, FR-60, FR-100 | 28 Dec 2026 | Yes | In review, KAN-36 |
| CR-08 | Registration always creates an EMPLOYEE | FR-03, FR-08, FR-09 | 28 Dec 2026 | Yes | Partly on `main`, rest in review, KAN-37 |
| CR-09 | Deadline for the first response | FR-44, FR-45 | 28 Dec 2026 | No, it adds a rule | In review, KAN-38 |

## CR-01: Priority escalation

| Field | Record |
|---|---|
| Requester | Not recorded: ____ |
| Source | The course guide suggests this change for topic 4. KAN-17 and the comment in `EscalationService` call it the "Change Challenge". Whether the instructor also asked for it separately is not recorded. |
| Reason | Not recorded: ____ |
| Old behavior | Priority was set when the request was created and never changed (`23f1b4c`). |
| New behavior | An AT_RISK request without a technician, or a BREACHED request, moves up one priority level. CRITICAL stays CRITICAL. RESOLVED and CLOSED requests do not change. |
| Impact | New service, audit entry PRIORITY_ESCALATED, manager report page. A shorter deadline applies to the SLA status after an escalation (SRS section 9, issue 15, still open). |
| Decision and approver | Implemented. Approver not recorded: ____ |
| Implementation | `b84ca3b` (9 December). `7b65e61` (16 December) added a notification for the requester and the technician. |
| Tests | `EscalationServiceTest`, 11 tests in the first version |
| Regression result | The [first CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/48296265354) failed in two `ReportingServiceTest` tests from the same commit. After `970dce0` the [next run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/48498765604) was green. |

## CR-02: Switch for email notifications

| Field | Record |
|---|---|
| Requester | Not recorded: ____ |
| Source | KAN-23 asks for a page with notification preferences. |
| Reason | Not recorded: ____ |
| Old behavior | An email was sent whenever the user had stored an address. The only way to stop it was to delete the address (`5da89c5`). |
| New behavior | An email is sent only if an address is stored and the switch is on. Accounts created before the switch existed count as on. In-app notifications do not change. |
| Impact | New field on the user, profile page, `NotificationService` |
| Decision and approver | Merged in [pull request 1](https://github.com/mehmetusta03/it-helpdesk/pull/1) without a review. Approver not recorded: ____ |
| Implementation | `1054c3f` (16 December) |
| Tests | `9fbcf59`: `updatesProfileAndRespectsEmailToggle`, `emailNotifications_defaultEnabled` |
| Regression result | [CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/49891209827) green after the merge |

## CR-03: Notifications belong to their recipient

| Field | Record |
|---|---|
| Requester | Not recorded: ____ |
| Source | SRS section 9, issue 8, found while writing SRS version 1.0 |
| Reason | Any signed-in user could change another person's notification. |
| Old behavior | A notification was found by its number only. |
| New behavior | It is found by its number and the signed-in recipient. A foreign number and a missing number give the same error. |
| Impact | Repository query, service and controller. Existing tests were updated to the new service contract. |
| Decision and approver | Implemented. Approver not recorded: ____ |
| Implementation | `eba8bbb` (28 December) |
| Tests | `Week6RegressionTest`, `NotificationServiceTest`; see the [regression report](../week6-regression-report.md) |
| Regression result | 187 tests passed. [CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52299038844) green |

## CR-04 to CR-09: proposed on 28 December 2026

The new behavior below is implemented in [pull request 10](https://github.com/mehmetusta03/it-helpdesk/pull/10). It is not merged and no team member's approval is recorded yet. The new requirement IDs come from the SRS update in pull request 8, which is also not merged yet. The course gives no values for the reopening limit or the response deadlines, so these are the project's own choices and should be discussed with the client role-player.

| Field | Record |
|---|---|
| Requester | Ensar, team member, asked on 28 December to close the gaps found in the audit. Client view: none yet, KAN-45 |
| Source | Gap audit of 28 December, course guide topic 4 (transition permissions, resolution criteria, reopening limits, response deadlines), SRS section 9, issues 1, 5 and 6 |
| Reason | The audit reopened one request 11 times, resolved a request without a note, let unrelated users change and read requests, and registered a MANAGER with a one-character password. It also found that the SLA covers only the time to resolution. |

| ID | Old behavior | New behavior | Red and Green commits | Approver and date |
|---|---|---|---|---|
| CR-04 | Reopening is not limited | At most 3 reopenings. The fourth is rejected for everyone, including a MANAGER, and the request stays RESOLVED. | `2a7b8a6`, `03d8f1f`, written with a limit of 2; merge commit `003d3ce` raises it to 3 to match `main` | ____ |
| CR-05 | RESOLVED without a note is accepted | A non-blank note from the assigned technician or a MANAGER is required. Reopening clears the note, so the next resolution needs a new one. | `095fabf`, `bd0f43b` | ____ |
| CR-06 | Any technician can process a request, and any employee can reopen or close one | The assigned technician or a MANAGER sets IN_PROGRESS and RESOLVED. The requester or a MANAGER sets CLOSED and REOPENED. | `90859cd`, `a25fb45` | ____ |
| CR-07 | Any signed-in user can open a request | An EMPLOYEE sees only their own requests. A TECHNICIAN or a MANAGER sees all. | `055fdb1`, `6f49109` | ____ |
| CR-08 | The role is chosen on the registration page; password length is checked only in the browser | Role is always EMPLOYEE; the server requires 8 characters. A MANAGER gives other roles later. | `72b54b0`, `5890bf7`; first manager and roles: `cd8cd69`, `d64cc6c` | ____ |
| CR-09 | Only the time to resolution has a deadline | First response within 30 minutes (CRITICAL), 1 hour (HIGH), 4 hours (MEDIUM) or 8 hours (LOW) | `8efedc0`, `9831caf` | ____ |

Regression result reported in the pull request: 240 tests pass after merging `main` (`003d3ce`), and CI is green on that commit. The Red commits were run locally and have no CI run of their own.

### What is already on `main`

Commit `99f703e` (29 December, pushed without a pull request) added simpler versions of three of these rules:

| ID | On `main` | Only in pull request 10 |
|---|---|---|
| CR-04 | At most 3 reopenings | Counts earlier reopenings from the audit log |
| CR-05 | A non-blank note is required | Only the assigned technician or a MANAGER; reopening clears the note |
| CR-08 | MANAGER cannot be chosen at registration | TECHNICIAN cannot be chosen either; 8-character password check on the server |

The tests for them (`da979ec`) do not compile on `main`, so CI has been red there since `3a83235`: [CI run](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52488862885). Pull request 10 contains the fix.

Fill in the approver and date from the review. If the client role-player disagrees with a rule, add a new row instead of editing the old one.

## Template for the next change

| Field | Record |
|---|---|
| ID and title | CR-__ |
| Date and requester | |
| Source and reason | |
| Affected requirements | |
| Old acceptance criterion | |
| New acceptance criterion | |
| Impact on code, data, tests and documents | |
| Decision, approver and date | |
| Card, pull request and commits | |
| Tests replaced on purpose, and why | |
| Regression result (CI run) | |
