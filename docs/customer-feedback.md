# Customer Feedback Report

**Project:** IT Help Desk and Service Request Workflow  
**Status:** One session on 30 December 2026. The client accepted the changed rule on the same day.

This is a student project without a real customer. A person outside the team plays the client.

## Session 1: Requirements Review

| Field | Value |
|---|---|
| **Date** | 30 December 2026, almost 30 minutes, ended at about 18:15 |
| **Client role-player** | A school friend of Mehmet, not a member of the team |
| **Team member** | Mehmet Usta |
| **How** | Mehmet showed the application and asked the questions |

The questions were prepared with Claude. The answers are translated from Mehmet's notes; they are not word-for-word quotes.

| # | Question | Answer | Decision |
|---|---|---|---|
| 1 | Was anything difficult or unclear when creating a request? | No | None |
| 2 | Are the SLA times right (critical 4 h, high 8 h, medium 24 h, low 72 h)? | Yes | Times stay |
| 3 | A request can be reopened three times. Is that right? | No. What if the problem is still not solved after the fourth time? | **Changed**, CR-12 |
| 3a | What should happen after three times: no limit, only a manager can reopen, or something else? | Only a manager should be able to reopen | CR-12 |
| 4 | Only a manager changes the priority and decides whether the deadline starts again. Is that suitable? | Yes | Rule stays (FR-57) |
| 5 | The first response time is not measured. Is that a problem for this version? | It would be nicer to have it | Stays deferred for this release (CR-11), wish recorded |
| 6 | What is the most important thing that is missing? | Nothing comes to mind now | None |

**Observation:** during question 3 they first did not find how to reopen a request. The option is called REOPENED in the "Durum Değiştir" (change status) box
and appears only when the request is RESOLVED. Since KAN-50 the box shows Turkish names, here "Yeniden Açıldı", and the user guide explains the step.

**Limits:** one person and one session, and the client watched the application instead of using it. The answers do not represent a real IT department.

## Follow-up: Changed Reopening Rule

| Field | Value |
|---|---|
| **Date** | 30 December 2026, about 19:48 |
| **What was tried** | Request 7 was reopened three times. After that the requester's page offered only CLOSED and said that only a manager can reopen the request. |
| **Answer of the client** | Accepted. The client finds the rule sensible: if a problem is not solved after many attempts, the manager can step in. |

Mehmet passed on the answer. Burakhan tested the manager's side in the review of pull request 24.

## Internal Findings

The team found these issues during development. They are not client feedback.

| # | Issue | Found By | Resolution |
|---|-------|----------|------------|
| 1 | MANAGER role accessible via self-registration | Internal testing | Fixed — every new account is an EMPLOYEE, managers give roles (KAN-37) |
| 2 | Requests can be resolved without explanation | Internal testing | Fixed — resolution notes are required |
| 3 | No limit on reopening requests | Internal testing | Fixed — limit of 3, later changed by CR-12 |
| 4 | Notification ownership not verified | Code review | Fixed — lookup by ID and signed-in user |
| 5 | Reopened requests missing from Kanban board | Internal testing | Fixed — REOPENED column added to the boards |
