# Definition of Done

**Project:** IT Help Desk and Service Request Workflow  
**Methodology:** Kanban  
**Initial agreement:** Week 1 (25 November 2026)

---

## Criteria

A work item is considered Done only when all of the following conditions are met:

1. **Acceptance criteria** defined for the work item are satisfied
2. **Automated tests** (unit and integration) are written and passing
3. **Code review** has been completed by at least one other team member
4. **CI pipeline** (build + test) passes on the target branch
5. **Documentation** is updated if the change affects requirements, API, or deployment
6. **No unresolved critical defect** prevents the intended use of the feature

## Changes Over Time

| Date | Change | Reason |
|------|--------|--------|
| 9 Dec 2026 (Week 3) | Added: "Accessibility check passes (zero axe-core violations)" | NFR-19 compliance after UI development started |
| 22 Dec 2026 (Week 5) | Added: "Docker deployment verified with `docker compose up --build`" | Ensuring reproducibility after deployment pipeline was established |

## Code Completion vs Release Readiness

- **Code complete:** All criteria above are met for the individual work item
- **Release ready:** All work items in the release are code-complete, the main branch CI is green, deployment documentation is current, and the Docker image builds and starts successfully with health checks passing
