# Requirement Change Log

**Project:** IT Help Desk and Service Request Workflow  
**Baseline established:** Week 2 (8 December 2026)

---

## Change Requests

### CR-01: Priority-Based Escalation Policy (Change Challenge)

| Field | Value |
|-------|-------|
| **Request ID** | CR-01 |
| **Requester** | Course instructor (change challenge) |
| **Date** | 15 December 2026 (Week 3) |
| **Reason** | The topic description requires a "priority-based escalation policy" as the change challenge. At-risk and breached requests should be automatically escalated to ensure timely resolution. |
| **Affected Requirements** | New: FR-50, FR-51, FR-52, FR-53, FR-54, FR-55, FR-56. Modified: UC17 added to use case model. |
| **Impact Analysis** | Requires new EscalationService, changes to ServiceRequest entity (priority field mutation), new audit log type (PRIORITY_ESCALATED), new notification type, and new manager UI endpoint. Moderate impact on existing state machine (priority changes do not affect status). |
| **Decision** | Approved — implemented in Week 4 |
| **Implementation Status** | Complete. Commits: Week 4 implementation by Mehmet Usta. All escalation tests passing. |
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
