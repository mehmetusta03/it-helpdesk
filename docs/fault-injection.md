# Fault Injection Evidence

**Project:** IT Help Desk and Service Request Workflow  
**Status:** Not yet performed

---

## Planned Test

**Rule under test:** FR-40 — SLA durations by priority (CRITICAL: 4h, HIGH: 8h, MEDIUM: 24h, LOW: 72h)

**Method:**
1. In `SlaService.java`, change CRITICAL duration from 4 hours to 8 hours
2. Run `mvn -Dtest=SlaServiceTest test`
3. Record the actual test output showing failures
4. Revert the change
5. Run tests again, record green output

**Expected outcome:** `SlaServiceTest` should detect the change and fail on deadline calculations.

This document will be updated with real terminal output once the test is performed.
