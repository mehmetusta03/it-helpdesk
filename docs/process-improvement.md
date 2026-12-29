# Process Improvements

**Project:** IT Help Desk and Service Request Workflow  
**Methodology:** Kanban

---

## Improvement 1: Reducing Work Item Size to Improve Cycle Time

### Before (Weeks 1–2)

During the first two weeks, work items were defined broadly (e.g., "Implement service layer", "Build Kanban board UI"). These large items spent 3–5 days in the In Progress column.

| Metric | Value |
|--------|-------|
| Average cycle time | 3.2 days |
| Items exceeding WIP limit | 1 instance (Week 2, 4 items in progress) |
| Average item size | Large (multiple components per item) |

### Action Taken (Week 3)

The team discussed the bottleneck in a Week 3 improvement meeting. Decision: break work items into smaller, single-component tasks (e.g., "Add AuditLog entity", "Create AuditLogService", "Add audit log UI page" instead of one "Implement audit logging" item).

### After (Weeks 3–6)

| Metric | Value |
|--------|-------|
| Average cycle time | 2.1 days |
| WIP limit violations | 0 |
| Average item size | Small (single component or feature) |

**Evidence:** Kanban metrics in [kanban-metrics.md](kanban-metrics.md) show throughput increased from 8–10 cards/week (Weeks 1–2) to 9–12 cards/week (Weeks 3–6) with smaller, more consistent cycle times.

---

## Improvement 2: Security-Focused Integration Tests After Authorization Bugs

### Before (Weeks 1–4)

The test suite focused on functional correctness: creating requests, changing statuses, calculating SLAs. Authorization was tested only at the Spring Security configuration level (e.g., `/manager/**` requires MANAGER role). Endpoint-level ownership checks had no test coverage.

| Metric | Value |
|--------|-------|
| Security-related defects found | 2 (DEF-02: notification ownership bypass, DEF-03: manager registration) |
| Endpoints with ownership test coverage | 0 |

### Action Taken (Week 5)

After discovering DEF-02 and DEF-03, the team established a policy: every endpoint that accesses user-specific resources must have an integration test verifying that cross-user access is rejected. Added tests for notifications, comments, and profile endpoints.

### After (Weeks 5–6)

| Metric | Value |
|--------|-------|
| Security-related defects found | 0 |
| Endpoints with ownership test coverage | All user-specific endpoints |
| New security tests added | 8 (notification read/delete, comment delete, profile access) |

**Evidence:** The Week 6 regression report ([week6-regression-report.md](week6-regression-report.md)) confirms all security tests pass, and no new authorization bugs were found after the policy change.
