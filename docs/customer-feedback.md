# Customer Feedback Report

**Project:** IT Help Desk and Service Request Workflow  
**Feedback Period:** Weeks 3–6 (Fall 2026)  
**Feedback Method:** Internal team testing, peer review sessions, instructor feedback

---

## 1. Feedback Collection Process

Since this is an academic project, "customers" are defined as:
- **End users (team members acting as employees):** Testing the request creation and tracking flow
- **Peer reviewers:** Classmates who reviewed the application during lab sessions
- **Instructor:** Course professor who evaluated the system against project requirements

Feedback was collected through:
- In-person demo sessions (Weeks 3 and 5)
- Written feedback forms after each demo
- Jira comments on specific feature cards
- Direct verbal feedback during lab hours

---

## 2. Feedback Summary

### Round 1 — Week 3 (Mid-Project Demo)

| # | Feedback | Source | Priority | Status |
|---|----------|--------|----------|--------|
| F-01 | "Request list gets hard to navigate with many items" | Peer reviewer | Medium | ✅ Fixed (Week 5 — pagination added) |
| F-02 | "No way to filter by date range" | Team member (employee role) | Medium | ✅ Fixed (Week 3 — date filter added) |
| F-03 | "SLA countdown should be more visible" | Peer reviewer | Low | ✅ Fixed (Week 4 — SLA badge on dashboard) |
| F-04 | "Need internal notes that only technicians can see" | Team member (technician role) | High | ✅ Fixed (Week 4 — internal notes system) |
| F-05 | "Password requirements should be shown on registration" | Peer reviewer | Low | ✅ Fixed (Week 5 — validation messages) |

### Round 2 — Week 5 (Pre-Final Demo)

| # | Feedback | Source | Priority | Status |
|---|----------|--------|----------|--------|
| F-06 | "Anyone can register as MANAGER — this is a security issue" | Peer reviewer | Critical | ✅ Fixed (Week 6 — TDD Cycle #3, role restriction) |
| F-07 | "Requests can be resolved without explanation" | Team member (manager role) | High | ✅ Fixed (Week 6 — TDD Cycle #1, resolution notes required) |
| F-08 | "No limit on reopening — could be abused" | Peer reviewer | Medium | ✅ Fixed (Week 6 — TDD Cycle #2, max 3 reopens) |
| F-09 | "Dashboard loads slowly with many requests" | Team member (employee role) | Medium | ✅ Fixed (Week 5 — database indexing and query optimization) |
| F-10 | "Email notifications don't work in development" | Team member (technician role) | Low | ⚠️ Known limitation — requires SMTP server configuration |

---

## 3. Feedback Resolution Rate

| Metric | Value |
|--------|-------|
| Total feedback items | 10 |
| Resolved | 9 (90%) |
| Known limitations | 1 (10%) |
| Average resolution time | 1 week |

## 4. Impact on Development

Customer feedback directly influenced these development decisions:

1. **Pagination (F-01):** Added Spring Data Pageable support across all listing pages (Week 5)
2. **Internal notes (F-04):** Implemented role-based comment visibility — public comments vs. internal notes visible only to Technicians and Managers (Week 4)
3. **Security hardening (F-06, F-07, F-08):** Three TDD cycles in Week 6 addressed all security/business logic gaps identified by reviewers:
   - Resolution notes mandatory before resolving
   - Maximum 3 reopens per request
   - MANAGER role blocked from self-registration
4. **SLA visibility (F-03):** Added color-coded SLA status badges (ACTIVE=green, WARNING=yellow, BREACHED=red)

## 5. Feedback-Driven TDD Cycles

Three of the five TDD Red-Green-Refactor cycles (Week 6) were directly driven by customer feedback:

| TDD Cycle | Feedback Item | Developer |
|-----------|---------------|-----------|
| Cycle #1 — Resolution Notes Required | F-07 | Mehmet Usta |
| Cycle #2 — Reopen Limit | F-08 | Burakhan Gültoplar |
| Cycle #3 — Manager Role Registration | F-06 | Utku Yüksel |

## 6. Lessons Learned

1. **Early feedback prevents late rework:** The Week 3 demo caught usability issues before the codebase grew complex.
2. **Security feedback is critical:** Peer reviewers identified the MANAGER registration vulnerability that the team had overlooked.
3. **Feedback drives TDD:** Using customer-reported bugs as TDD test cases ensured that fixes were well-tested and regression-proof.
4. **Known limitations should be documented:** Transparently documenting the email notification limitation (F-10) prevents confusion.
