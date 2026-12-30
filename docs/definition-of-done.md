# Definition of Done

**Project:** IT Help Desk and Service Request Workflow  
**Methodology:** Kanban  
**Written down:** 29 December 2026 (Week 6). Until then the team had no written definition.

---

## Criteria

A work item is considered Done only when all of the following conditions are met:

1. **Acceptance criteria** defined for the work item are satisfied
2. **Automated tests** (unit and integration) are written and passing
3. **Code review:** at least one other team member has approved the pull request
4. **CI pipeline** passes: build and tests, Docker image, and smoke test with browser tests
5. **Documentation** is updated if the change affects requirements, API, or deployment
6. **No unresolved critical defect** prevents the intended use of the feature

## Changes Over Time

| Date | Change | Reason |
|------|--------|--------|
| 29 December 2026 | First written version | Course requirement |
| 30 December 2026 | Criteria 3 and 4 are enforced by GitHub: one approval and three green checks before a merge | Five pull requests broke `main` on 29 December (DEF-07) |

## Code Completion vs Release Readiness

- **Code complete:** All criteria above are met for the individual work item
- **Release ready:** All work items in the release are code-complete, the main branch CI is green, deployment documentation is current, and the Docker image builds and starts successfully with health checks passing
