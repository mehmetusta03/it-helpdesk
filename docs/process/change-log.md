# Requirement Change Log

This log covers changes to requirements after the first version of a rule was in the code. The SRS has its own version history.

**How to read it:** "Not recorded" means that no document, card or commit gives the answer. The team fills it in only if someone really knows it. No client approval is recorded for any change so far.

## Overview

| ID | Change | Requirements | Date | Changes an implemented rule | Status |
|---|---|---|---|---|---|
| CR-01 | Priority rises when the SLA is at risk or breached | FR-50 to FR-56, FR-93 | 9 Dec 2026 | Yes | Implemented |
| CR-02 | Users can switch email notifications off | FR-110, FR-121, FR-123 | 16 Dec 2026 | Yes | Implemented |
| CR-03 | Only the recipient can mark or delete a notification | FR-94 | 28 Dec 2026 | Yes | Implemented |
| CR-04 | Limit on reopening a request | FR-21 | 28 Dec 2026 | Yes | Proposed, KAN-33 |
| CR-05 | Resolution note required before RESOLVED | FR-14, FR-21 | 28 Dec 2026 | Yes | Proposed, KAN-34 |
| CR-06 | Status changes only by the people involved | FR-14, FR-23 | 28 Dec 2026 | Yes | Proposed, KAN-35 |
| CR-07 | Request details only for the people involved | FR-12 | 28 Dec 2026 | Yes | Proposed, KAN-36 |
| CR-08 | Registration always creates an EMPLOYEE | FR-03 | 28 Dec 2026 | Yes | Proposed, KAN-37 |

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

## CR-04 to CR-08: proposed on 28 December 2026

| Field | Record |
|---|---|
| Requester | Ensar, team member, asked on 28 December to close the gaps found in the audit. Client view: none yet, KAN-45 |
| Source | Gap audit of 28 December, course guide topic 4 (transition permissions, resolution criteria, reopening limits), SRS section 9, issues 1, 5 and 6 |
| Reason | The audit reopened one request 11 times, resolved a request without a note, let unrelated users change and read requests, and registered a MANAGER with a one-character password. |

| ID | Old behavior | New behavior | Pull request, Red and Green commits | Approver and date |
|---|---|---|---|---|
| CR-04 | Reopening is not limited | A limit applies. Value: ____ | ____ | ____ |
| CR-05 | RESOLVED without a note is accepted | A non-blank note is required | ____ | ____ |
| CR-06 | Any technician can process a request, and any employee can reopen or close one | Only the people involved can | ____ | ____ |
| CR-07 | Any signed-in user can open a request | Only the people involved can | ____ | ____ |
| CR-08 | The role is chosen on the registration page; password length is checked only in the browser | Role is always EMPLOYEE; the server requires 8 characters | ____ | ____ |

Fill in the last two columns from the pull request and its review. If the client role-player disagrees with a rule, add a new row instead of editing the old one.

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
