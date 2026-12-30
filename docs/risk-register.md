# Risk Register

**Project:** IT Help Desk and Service Request Workflow  
**Written down:** 29 December 2026 (Week 6)  
**Last reviewed:** 30 December 2026

---

| ID | Risk | Owner | Likelihood | Impact | Mitigation | Status |
|----|------|-------|------------|--------|------------|--------|
| R-01 | **Short timeline (6 weeks)** — scope may exceed available time, leading to incomplete features or missing process evidence | Mehmet Usta | High | High | Narrow MVP to core ticket workflow (create, assign, resolve, close). Explicitly defer email integration, caching, and advanced filtering UI. Prioritize process evidence alongside feature work. | **Materialized** — Timeline was tight but managed by keeping scope narrow. Some features (UI filtering, caching) were deferred as planned (SRS Section 9, items 13). |
| R-02 | **Team inexperience with Spring Security** — authorization bugs or insecure defaults may go undetected | Mehmet Usta | Medium | High | Mehmet Usta takes responsibility for security configuration. Conduct code review for all security-related changes. Add integration tests for role-based access. | **Materialized partially** — DEF-02 (notification ownership) and DEF-03 (manager registration) were caught in Week 5 testing. Both fixed with TDD in Week 6. |
| R-03 | **Database migration failures** — Flyway migrations may break existing data or fail on production schema | Ruhi Ensar | Medium | Medium | Use Flyway (since 17 December). Test migrations with Docker Compose (clean database). Keep migrations additive where possible. | **Mitigated** — V2 to V4 were applied without errors. CI updates a filled database on every pull request. There is no production environment. |
| R-04 | **CI pipeline instability** — flaky tests or configuration issues may block integration | Utku Yüksel | Medium | Medium | Use H2 for tests to avoid external database dependency. Keep test suite fast (target < 60 seconds). Monitor pipeline failures and fix immediately. | **Materialized** — 10 of 80 pipeline runs failed. Most were due to test environment setup issues and dependency resolution. Failures were diagnosed and corrected. (Count as of 29 December.) On 29 December pull requests were merged without waiting for CI, and the tests on `main` failed for about 15 minutes (DEF-07). Merging now requires green checks. |
| R-05 | **Scope creep from change challenge** — escalation policy adds complexity to the state machine and reporting | Mehmet Usta | Medium | Medium | Implement escalation as an isolated service that does not modify the core state machine transitions. Priority changes are independent of status changes. | **Mitigated** — Escalation was implemented in Week 3 without disrupting existing status transitions. |
| R-06 | **Single point of failure for DevOps** — Ruhi Ensar is the only team member experienced with Docker and deployment | Ruhi Ensar | Low | High | Document all deployment steps in deployment.md. Conduct independent setup attempt by another team member (Utku). Cross-train team on Docker Compose basics. | **Mitigated** — A person outside the team installed the product with the README in about 15 minutes, and the rollback was tested (KAN-47). |
