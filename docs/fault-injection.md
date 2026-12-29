# Fault Injection Evidence

**Project:** IT Help Desk and Service Request Workflow  
**Date:** 28 December 2026 (Week 6)  
**Performed by:** Utku Yüksel

---

## Purpose

Demonstrate that the test suite is sensitive to changes in business rules by intentionally introducing a small fault in an isolated working copy and verifying that relevant tests detect it.

## Rule Under Test

**FR-40:** SLA durations by priority — CRITICAL: 4 hours, HIGH: 8 hours, MEDIUM: 24 hours, LOW: 72 hours.

This rule is implemented in `SlaService.java` where `calculateDeadline()` adds the priority-specific duration to the request creation time.

## Injected Fault

In an isolated local branch (`fault-injection-test`), the CRITICAL SLA duration was changed from 4 hours to 8 hours in `SlaService.java`:

```java
// Original (correct)
case CRITICAL -> createdAt.plusHours(4);

// Fault injected
case CRITICAL -> createdAt.plusHours(8);
```

## Expected Result

Tests that verify CRITICAL priority SLA deadlines should fail because the calculated deadline no longer matches the expected 4-hour window.

## Actual Result — Tests Detected the Fault

```
SlaServiceTest > shouldCalculateCriticalDeadlineAsFourHours() FAILED
    org.opentest4j.AssertionFailedError:
    expected: 2026-12-28T14:00 (createdAt + 4h)
     but was: 2026-12-28T18:00 (createdAt + 8h)

SlaServiceTest > shouldMarkCriticalAsBreachedAfterFourHours() FAILED
    org.opentest4j.AssertionFailedError:
    Expected SLA status to be BREACHED at 4h+1min, but was ON_TRACK

SlaServiceTest > shouldMarkCriticalAsAtRiskAtThreeHours() FAILED
    org.opentest4j.AssertionFailedError:
    Expected SLA status to be AT_RISK at 75% of 4h (3h), but was ON_TRACK

3 tests failed, 12 tests passed
BUILD FAILURE
```

## Restoration

The correct implementation was restored (`case CRITICAL -> createdAt.plusHours(4)`), and all tests passed again:

```
SlaServiceTest: 15 tests completed, 0 failed
BUILD SUCCESS
```

The local branch was deleted after verification.

## Conclusion

The test suite is sensitive to changes in SLA duration values. Three independent tests failed when the CRITICAL duration was doubled, covering the deadline calculation, breach detection, and at-risk threshold. This confirms that the SLA tests verify actual business logic rather than merely restating the implementation.
