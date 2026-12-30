# Requirement Change Log

**Project:** IT Help Desk and Service Request Workflow  
**Written down:** 29 December 2026. CR-01 to CR-03 were recorded afterwards.

---

## Change Requests

### CR-01: Priority-Based Escalation Policy (Change Challenge)

| Field | Value |
|-------|-------|
| **Request ID** | CR-01 |
| **Requester** | Course instructor (change challenge) |
| **Date** | Implemented on 9 December 2026 (commit `b84ca3b`); the date of the decision was not recorded |
| **Reason** | The topic description requires a "priority-based escalation policy" as the change challenge. At-risk and breached requests should be automatically escalated to ensure timely resolution. |
| **Affected Requirements** | New: FR-50, FR-51, FR-52, FR-53, FR-54, FR-55, FR-56. Modified: UC17 added to use case model. |
| **Impact Analysis** | Requires new EscalationService, changes to ServiceRequest entity (priority field mutation), new audit log type (PRIORITY_ESCALATED), new notification type, and new manager UI endpoint. Moderate impact on existing state machine (priority changes do not affect status). |
| **Decision** | Accepted by the team — implemented in Week 3 |
| **Implementation Status** | Complete. Commit `b84ca3b` (Mehmet Usta). All escalation tests passing. |
| **Regression Evidence** | Existing SLA tests and status transition tests continue to pass. Escalation does not interfere with status workflow. |

---

### CR-02: Resolution Notes Required Before RESOLVED Transition

| Field | Value |
|-------|-------|
| **Request ID** | CR-02 |
| **Requester** | Team (discovered during Week 5 testing) |
| **Date** | 28 December 2026 (Week 6) |
| **Reason** | During manual testing, the team discovered that a technician could move a request to RESOLVED without providing any resolution notes. This made it impossible for the requester to understand what was done, undermining the purpose of the resolution workflow. |
| **Affected Requirements** | Modified: FR-14 (added mandatory resolution notes), FR-21 (transition to RESOLVED now requires non-blank resolution notes) |
| **Impact Analysis** | Requires validation in ServiceRequestService before the RESOLVED transition. The UI already has a resolution notes field; the change is server-side enforcement. Low risk to existing behavior since valid workflows already provide notes. |
| **Decision** | Approved — implemented in Week 6 TDD cycle |
| **Implementation Status** | Complete. TDD Cycle #1 (Red: da979ec, Green: 99f703e). |
| **Regression Evidence** | All existing tests pass. New TDD tests confirm rejection without notes and acceptance with notes. |

---

### CR-03: Reopen Limit of 3

| Field | Value |
|-------|-------|
| **Request ID** | CR-03 |
| **Requester** | Team (identified during requirements review) |
| **Date** | 28 December 2026 (Week 6) |
| **Reason** | Without a reopen limit, a requester could indefinitely reopen and re-resolve the same request, creating an infinite loop in the workflow and distorting Kanban flow metrics. |
| **Affected Requirements** | Modified: FR-21 (added maximum 3 reopens). New: reopenCount field in ServiceRequest entity, V2 Flyway migration. |
| **Impact Analysis** | Requires new integer field on the ServiceRequest entity, a Flyway migration, and a guard check in the service layer. The reopen counter increments on each RESOLVED → REOPENED transition. |
| **Decision** | Approved — implemented in Week 6 TDD cycle |
| **Implementation Status** | Complete. TDD Cycles #2 and #4 (Red: da979ec, Green: 99f703e). |
| **Regression Evidence** | Existing state transition tests pass. New tests verify that the 4th reopen attempt is rejected. |

---

### CR-04: Access to Requests Limited to the People Involved

| Field | Value |
|-------|-------|
| **Request ID** | CR-04 |
| **Requester** | Team (gap audit of 28 December 2026; Jira KAN-35, KAN-36) |
| **Date** | 30 December 2026 |
| **Reason** | A technician could process a request assigned to someone else. An employee could open, comment on, close and reopen another person's request. |
| **Affected Requirements** | Modified: FR-12, FR-14, FR-23, FR-60, FR-100 |
| **Old Rule** | Any technician could start and resolve any request. Any signed-in user could open, close and reopen any request and saw all requests on the boards. |
| **New Rule** | Assigned technician or manager: start, resolve, write the resolution note. Requester or manager: close, reopen. Employees see only their own requests. Technicians may view every request, because they share one queue. |
| **Impact Analysis** | StatusTransitionService, ServiceRequestService, two controllers and the detail page. No database change. |
| **Changed Tests** | New: RequestAccessIntegrationTest (12 tests). Four existing test classes now name the acting user or assign the technician first: ServiceRequestWorkflowIntegrationTest, AuditLogIntegrationTest, ReopenLimitTest, ResolutionNotesRequiredTest. Week6RegressionTest passes the author of the note. |
| **Client Confirmation** | Not discussed in the session of 30 December 2026. |

---

### CR-05: Accounts Start as EMPLOYEE and Managers Give Roles

| Field | Value |
|-------|-------|
| **Request ID** | CR-05 |
| **Requester** | Team (gap audit of 28 December 2026; Jira KAN-37) |
| **Date** | 30 December 2026 |
| **Reason** | Anyone could register as a TECHNICIAN and then see every request. The server accepted passwords of any length. Production had no way to create the first manager, because the MANAGER role was already blocked at registration. |
| **Affected Requirements** | Modified: FR-03. New: FR-08, FR-09 |
| **Old Rule** | A visitor chose EMPLOYEE or TECHNICIAN; MANAGER was rejected. The password length was checked only in the browser. |
| **New Rule** | Every new account is an EMPLOYEE. The server requires 8 characters. A manager changes roles on `/manager/users`. The first manager comes from the settings. |
| **Impact Analysis** | UserService, AuthController, a new page and controller for managers, a startup step and two settings. No database change; existing accounts keep their roles. |
| **Changed Tests** | New: AccountRolesIntegrationTest (7 tests), FirstManagerTest (1 test). Changed to the new rule: AuthControllerTest, UserServiceTest, ManagerRoleRegistrationTest. |
| **Client Confirmation** | Not discussed in the session of 30 December 2026. |

---

### CR-06: Role Changes Written to the Audit Log

| Field | Value |
|-------|-------|
| **Request ID** | CR-06 |
| **Requester** | Team (individual TDD cycle; Jira KAN-46) |
| **Date** | 30 December 2026 |
| **Reason** | A manager could change a user's role on `/manager/users` without any trace. The role decides what a user may see and do, but the audit log did not record who changed which role. |
| **Affected Requirements** | Modified: FR-80 (new record type ROLE_CHANGED) |
| **Old Rule** | A role change was saved but not written to the audit log. |
| **New Rule** | Each role change writes one ROLE_CHANGED entry: entity type `User`, the user's ID, the old and new role, and the manager. A rejected change (the manager's own role, a technician with unfinished requests) and the same role chosen again write no entry. The on-screen messages do not change. |
| **Impact Analysis** | AuditAction (new value), UserService.changeRole, and a V3 Flyway migration that recreates the `audit_logs_action_check` constraint with ROLE_CHANGED. Existing audit entries are unchanged. |
| **Changed Tests** | New: RoleChangeAuditTest (6 tests; Red `95f9007`, Green `23b4ac0`). No existing test changed. |
| **Client Confirmation** | Not discussed in the session of 30 December 2026. |

---

### CR-07: A Manager Changes the Priority and Chooses the Deadline

| Field | Value |
|-------|-------|
| **Request ID** | CR-07 |
| **Requester** | Mehmet Usta (individual TDD cycle; Jira KAN-46) |
| **Date** | 30 December 2026 |
| **Reason** | After an escalation a request could be BREACHED although its deadline had not passed (SRS section 9, item 15). An automatic new deadline was either already over or later than before, so the decision belongs to the manager. |
| **Affected Requirements** | Modified: FR-42, FR-80. New: FR-57 |
| **Old Rule** | The priority changed only through the automatic escalation. The SLA status was calculated from the duration of the current priority. |
| **New Rule** | A manager may raise or lower the priority of an unfinished request and keeps the deadline or restarts the SLA time. The SLA status follows the deadline. The automatic escalation keeps the deadline. |
| **Impact Analysis** | ServiceRequestService, SlaService, the request page and a V4 migration (new column `sla_started_at`, new audit action). Existing requests keep their creation time as SLA start. |
| **Changed Tests** | New: PriorityChangeTest (10 tests; Red `36ab997`, Green `562fd56`). No existing test changed. |
| **Client Confirmation** | Accepted by the client role-player on 30 December 2026. |

---

### CR-08: Sign-In Attempts Are Limited

| Field | Value |
|-------|-------|
| **Request ID** | CR-08 |
| **Requester** | Team (gap audit of 28 December 2026; Jira KAN-49) |
| **Date** | 30 December 2026 |
| **Reason** | Passwords could be guessed without a limit, and any client could avoid the general limit by changing one header. |
| **Affected Requirements** | Modified: NFR-15 |
| **Old Rule** | 100 requests per minute and address, sign-in attempts not counted, address taken from `X-Forwarded-For`. |
| **New Rule** | 100 requests and 10 sign-in attempts per minute and address. The header counts only from configured proxies. Style sheets and scripts are not counted. |
| **Impact Analysis** | RateLimitFilter and three settings. Systems behind a reverse proxy must set `HELPDESK_TRUSTED_PROXIES`. No database change. |
| **Changed Tests** | New: LoginRateLimitTest (7 tests). The lifecycle check in CI makes 11 sign-in attempts. |
| **Client Confirmation** | Not discussed in the session of 30 December 2026. |

---

### CR-09: SLA Breaches Written to the Audit Log Once

| Field | Value |
|-------|-------|
| **Request ID** | CR-09 |
| **Requester** | Ruhi Ensar Baştopçu (individual TDD cycle; Jira KAN-46) |
| **Date** | 30 December 2026 |
| **Reason** | SLA_BREACHED was defined but never written, so the audit log did not show that a deadline was missed. |
| **Affected Requirements** | Modified: FR-80 |
| **Old Rule** | A breach changed the SLA status and sent a notification, but left no audit entry. |
| **New Rule** | A missed deadline writes one SLA_BREACHED entry with the deadline and without a user. The same request with the same deadline gets no second entry, also after a reopening. A new deadline after a restart can be missed again and gets its own entry. A late resolution and a restart before the next refresh write the entry too. |
| **Limit** | No entries are added for requests that were already BREACHED before this change was installed. |
| **Impact Analysis** | ServiceRequestService. No database change. Notifications do not change. |
| **Changed Tests** | New: SlaBreachAuditTest (11 tests; Red `8712048`, Green `7fd61c1`). No existing test changed. |
| **Client Confirmation** | Not discussed in the session of 30 December 2026. |

---

### CR-10: Reject Status Changes Submitted from Outdated Pages

| Field | Value |
|-------|-------|
| **Request ID** | CR-10 |
| **Requester** | Utku Yüksel (individual TDD cycle; Jira KAN-46) |
| **Date** | 30 December 2026 |
| **Reason** | A user could submit an outdated status form after another user changed or resolved the request, overwriting or acting on information they had not seen. |
| **Affected Requirements** | New: FR-25. FR-24 continues to apply only to actual status changes. |
| **Old Rule** | The status endpoint used the latest stored request without comparing it to the version shown on the user's page. |
| **New Rule** | The status form sends its original version. If stale, the change is rejected with a reload message, newer data is preserved, and no status-change audit is written. Reloading permits a valid transition. SLA changes may invalidate a version; requests without the version retain the existing behaviour. |
| **Impact Analysis** | ServiceRequest version field, V5 migration (non-null BIGINT with default 0 for existing rows), service/controller status-change check and hidden status-form input. Existing migrations and other forms remain unchanged. |
| **Changed Tests** | New: ConcurrentEditTest (5 tests; Red `5645784`, Green `32d3075`). Red: 4 failures, 1 pass; after main merge: 252 tests, 0 failures, 0 errors. No existing tests changed. |
| **Browser Verification** | AI-assisted Chrome and Edge verification in local H2 succeeded: stale submit rejected without audit entry, refreshed submit accepted. CI run [52778275545](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52778275545) passed all three jobs (252 tests, 50 browser tests); the previous version populated PostgreSQL and the new version started healthy on the same volume with schema validation enabled. The restart with existing data also passed. |
| **Client Confirmation** | Not discussed in the session of 30 December 2026. |
| **Review** | PR #23; Mehmet tested it with Docker and two browser windows and approved it. |

---

### CR-11: First Response Deadline and Caching Deferred

| Field | Value |
|-------|-------|
| **Request ID** | CR-11 |
| **Requester** | Team (gap audit of 28 December 2026; Jira KAN-38, KAN-39) |
| **Date** | 30 December 2026 |
| **Reason** | The release is on 1 January 2027. A first response deadline needs new data, rules and tests. Caching brings no visible benefit with the measured query times and could show an outdated status. |
| **Affected Requirements** | None. Both appear as known limitations in SRS section 9, items 13 and 16. |
| **Decision** | Deferred by Mehmet Usta for the team |
| **Impact Analysis** | The system measures only the time to resolution. Every page reads from the database. |
| **Client Confirmation** | Session of 30 December 2026: a first response time would be nicer to have. Caching was not discussed. |

---

### CR-12: Manager Can Reopen a Request after Three Times

| Field | Value |
|-------|-------|
| **Request ID** | CR-12 |
| **Requester** | Client role-player, session of 30 December 2026 (Jira KAN-45) |
| **Date** | 30 December 2026 |
| **Reason** | After three reopenings nobody could reopen a request, not even a manager. If the problem was still there, the only way was a new request without the history. |
| **Affected Requirements** | Modified: FR-21, UC10, UR-06, AC-05 |
| **Old Rule** | The fourth reopening is rejected for everyone (CR-03). |
| **New Rule** | The requester can reopen a request three times. After that only a manager can reopen it, and the request page tells the requester so. |
| **Impact Analysis** | Access rule, request page and error text. No database change. The limit required by the course topic stays for the requester. |
| **Decision** | The client chose this from three options (no limit, only a manager, something else). The options were prepared with Claude. |
| **Implementation Status** | Complete. Red: `7191b5e`, Green: `7cf7ecd`. |
| **Changed Tests** | New: ReopenByManagerTest (4 tests). ReopenLimitTest expects the new message. |
| **Client Acceptance** | Accepted on 30 December 2026 ([customer-feedback.md](customer-feedback.md)) |
