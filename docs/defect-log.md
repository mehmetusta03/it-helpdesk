# Defect Log

**Project:** IT Help Desk and Service Request Workflow  
**Period:** Weeks 1–6 (Fall 2026)

---

## Significant Defects

### DEF-01: REOPENED Requests Missing from Kanban Board

| Field | Detail |
|-------|--------|
| **Symptom** | After a request was reopened, it disappeared from both the dashboard and the full Kanban board. Users could only find it through the request list. |
| **Discovery Method** | Manual testing during Week 5 by Utku Yüksel |
| **Affected Behavior** | UC9 (View Kanban board), FR-60 |
| **Root Cause** | The Thymeleaf templates for `/dashboard` and `/kanban` only rendered four status columns (OPEN, IN_PROGRESS, RESOLVED, CLOSED). The REOPENED status was added to the state machine but never added to the board templates. |
| **Severity** | High — a reopened request becomes invisible on the primary workflow view |
| **Classification** | Integration (template vs. domain model mismatch) |
| **Corrective Action** | Added a dedicated REOPENED column to both board templates. Commit by Utku Yüksel in Week 5. |
| **Regression Evidence** | `Week6RegressionTest.reopenedRequestVisibleOnBoard()` verifies that a reopened request appears in the REOPENED column. Test passing since Week 6. |

---

### DEF-02: Notification Ownership Bypass

| Field | Detail |
|-------|--------|
| **Symptom** | Any authenticated user could mark as read or delete another user's notification by directly accessing `/notifications/{id}/read` or `/notifications/{id}/delete` with a known notification ID. |
| **Discovery Method** | Code review during Week 5 by Mehmet Usta |
| **Affected Behavior** | FR-94 (notification management), NFR-02 (authorization) |
| **Root Cause** | The NotificationService looked up the notification by ID only, without verifying that the authenticated user was the notification's recipient. |
| **Severity** | High — privacy and authorization violation |
| **Classification** | Logic (missing authorization check) |
| **Corrective Action** | Modified NotificationService to look up by both notification ID and authenticated user's ID. Returns 404 if the notification does not belong to the requesting user. |
| **Regression Evidence** | `Week6RegressionTest.otherUserCannotMutateNotification()` verifies that accessing another user's notification returns 403/404. Test passing since Week 6. |

---

### DEF-03: Manager Role Selectable at Self-Registration

| Field | Detail |
|-------|--------|
| **Symptom** | On the `/register` page, the MANAGER role appeared in the role dropdown. A new user could register as a manager and immediately access all management endpoints. |
| **Discovery Method** | Manual testing during Week 5 |
| **Affected Behavior** | FR-03 (registration), NFR-02 (authorization) |
| **Root Cause** | The registration form populated the role dropdown from `Role.values()` without filtering. The server-side controller also did not validate the submitted role value. |
| **Severity** | Critical — privilege escalation |
| **Classification** | Logic (missing input validation) |
| **Corrective Action** | Implemented in TDD Cycle #3 (Red: da979ec, Green: 99f703e). The register page now shows only EMPLOYEE and TECHNICIAN. The server rejects POST requests with MANAGER role. |
| **Regression Evidence** | `ManagerRoleRegistrationTest` verifies both that the form excludes MANAGER and that the POST is rejected with a 400 status. |

---

## Pattern Analysis

| Pattern | Occurrences | Prevention Action |
|---------|-------------|-------------------|
| Missing authorization checks | DEF-02, DEF-03 | Added security-focused integration tests in Week 6; all endpoints now have explicit role and ownership assertions |
| Template-domain mismatch | DEF-01 | Added board rendering tests that verify all five statuses appear as columns |
| Missing server-side validation | DEF-03 | Established team policy: all form inputs must be validated server-side, not only client-side |

## Lessons Learned

1. **DEF-02 → Test policy change:** After the notification ownership bug, the team added integration tests for all endpoints that access user-specific resources, verifying that cross-user access is rejected. This directly prevented similar issues in the comment and profile endpoints.

2. **DEF-01 → Template review policy:** After the missing Kanban column, the team established a practice of verifying UI templates against the domain model whenever a new enum value or status is added. This caught an issue with the email notification type display during Week 6.

3. **DEF-03 → TDD for security rules:** The manager registration bug demonstrated that security-critical behavior should be implemented through TDD to ensure the fix is verified before it is considered complete.
