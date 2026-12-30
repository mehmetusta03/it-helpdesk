# Fault Injection Evidence

**Project:** IT Help Desk and Service Request Workflow  
**Date:** 30 December 2026  
**Result:** the tests found the fault, and CI blocked the merge.

## Question

Would the tests notice if someone changed an important business rule by mistake?

**Rule:** FR-40, a CRITICAL request must be resolved within 4 hours.

## Steps

| Step | Commit | CI run | Result |
|---|---|---|---|
| Change CRITICAL from 4 to 8 hours in `Priority.java` | `e00b012` | [52807240696](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52807240696) | **267 tests, 3 failures** |
| Change it back to 4 hours | `5046694` | [52807561394](https://github.com/mehmetusta03/it-helpdesk/actions/runs/52807561394) | **267 tests, all passed** |

The fault was on its own branch in [pull request 26](https://github.com/mehmetusta03/it-helpdesk/pull/26), which was closed without a merge. It was never on `main`.

## Output with the Fault

```
SlaServiceTest.criticalPriority_deadlineIs4Hours:30 expected: <2026-11-26T13:00> but was: <2026-11-26T17:00>
SlaServiceTest.atExactly75Percent_isAtRisk:94 expected: <AT_RISK> but was: <ON_TRACK>
SlaServiceTest.resolvedAfterDeadline_isBreached:122 expected: <BREACHED> but was: <MET>
Tests run: 267, Failures: 3, Errors: 0, Skipped: 0
```

One test checks the duration itself. The other two show the effect: warnings would come too late, and a late solution would count as on time.

## Limits

This is one fault in one rule. It does not show that every wrong change would be found.

Claude chose the fault, made the change and ran the check in CI for Mehmet.
