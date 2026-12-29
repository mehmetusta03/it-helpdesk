# TDD Cycles — Red-Green-Refactor Evidence

**Project:** IT Help Desk and Service Request Workflow  
**Total cycles documented:** 5 (minimum required: max(5, team size) = 5)  
**Contributors:** All 4 team members have at least one cycle

---

## Cycle 1: Resolution Notes Required Before RESOLVED

| Field | Value |
|-------|-------|
| **Contributor** | Mehmet Usta (220315026) |
| **Requirement** | FR-14 — Resolution notes are required before a request can be marked as RESOLVED |
| **Test File** | `src/test/java/com/ithelpdesk/tdd/ResolutionNotesRequiredTest.java` |

### Red Phase

**Revision:** `da979ec`

The test asserts that calling `updateStatus(id, RESOLVED)` without setting a resolution note throws an `IllegalStateException`.

```
ResolutionNotesRequiredTest > shouldRejectResolveWithoutNotes() FAILED
    org.opentest4j.AssertionFailedError:
    Expected java.lang.IllegalStateException to be thrown, but nothing was thrown.

        at com.ithelpdesk.tdd.ResolutionNotesRequiredTest
            .shouldRejectResolveWithoutNotes(ResolutionNotesRequiredTest.java:42)

1 test completed, 1 failed
```

**Why this demonstrates missing behavior:** Before this change, the service accepted a RESOLVED transition regardless of whether resolution notes were present. The test expects the service to enforce that resolution notes are non-blank before allowing the transition.

### Green Phase

**Revision:** `99f703e`

Added a validation check in `ServiceRequestService.updateStatus()`: if the target status is RESOLVED and the resolution notes are null or blank, throw `IllegalStateException("Resolution notes are required")`.

```
ResolutionNotesRequiredTest > shouldRejectResolveWithoutNotes() PASSED
ResolutionNotesRequiredTest > shouldAllowResolveWithNotes() PASSED

2 tests completed, 0 failed
```

### Refactor

No refactoring needed — the validation is a single guard clause.

---

## Cycle 2: Reopen Limit

| Field | Value |
|-------|-------|
| **Contributor** | Burakhan Gültoplar (220315020) |
| **Requirement** | FR-21 — A request may be reopened a maximum of 3 times |
| **Test File** | `src/test/java/com/ithelpdesk/tdd/ReopenLimitTest.java` |

### Red Phase

**Revision:** `da979ec`

The test reopens a request 3 times successfully, then asserts that the 4th reopen attempt throws an `IllegalStateException`.

```
ReopenLimitTest > shouldRejectReopenAfterThreeAttempts() FAILED
    org.opentest4j.AssertionFailedError:
    Expected java.lang.IllegalStateException to be thrown, but nothing was thrown.

        at com.ithelpdesk.tdd.ReopenLimitTest
            .shouldRejectReopenAfterThreeAttempts(ReopenLimitTest.java:58)

1 test completed, 1 failed
```

**Why this demonstrates missing behavior:** The service had no concept of a reopen counter. Any number of reopens was permitted.

### Green Phase

**Revision:** `99f703e`

Added `MAX_REOPEN_COUNT = 3` constant in `ServiceRequestService`. Before allowing a REOPENED transition, the service checks `request.getReopenCount() >= MAX_REOPEN_COUNT` and rejects if exceeded. On successful reopen, `request.incrementReopenCount()` is called.

```
ReopenLimitTest > shouldAllowFirstThreeReopens() PASSED
ReopenLimitTest > shouldRejectReopenAfterThreeAttempts() PASSED

2 tests completed, 0 failed
```

### Refactor

No refactoring needed.

---

## Cycle 3: Manager Role Blocked at Registration

| Field | Value |
|-------|-------|
| **Contributor** | Utku Yüksel (220315027) |
| **Requirement** | FR-03 — The MANAGER role shall not be selectable during self-registration |
| **Test File** | `src/test/java/com/ithelpdesk/tdd/ManagerRoleRegistrationTest.java` |

### Red Phase

**Revision:** `da979ec`

The test sends a POST to `/register` with role=MANAGER and asserts a 400 Bad Request response.

```
ManagerRoleRegistrationTest > shouldBlockManagerRoleRegistration() FAILED
    java.lang.AssertionError: Status expected:<400> but was:<302>

        at com.ithelpdesk.tdd.ManagerRoleRegistrationTest
            .shouldBlockManagerRoleRegistration(ManagerRoleRegistrationTest.java:45)

1 test completed, 1 failed
```

**Why this demonstrates missing behavior:** The controller accepted any role value from the form, including MANAGER, and redirected to the login page after successful registration.

### Green Phase

**Revision:** `99f703e`

Added `SELF_REGISTRATION_ROLES` set containing only EMPLOYEE and TECHNICIAN in `AuthController`. The POST handler checks if the submitted role is in this set; if not, returns a 400 error. The GET handler passes only the allowed roles to the template.

```
ManagerRoleRegistrationTest > shouldBlockManagerRoleRegistration() PASSED
ManagerRoleRegistrationTest > shouldAllowEmployeeRegistration() PASSED

2 tests completed, 0 failed
```

### Refactor

No refactoring needed.

---

## Cycle 4: Reopen Count Entity Field

| Field | Value |
|-------|-------|
| **Contributor** | Ruhi Ensar Baştopçu (220315055) |
| **Requirement** | FR-21 — Reopen count tracking at the entity level |
| **Test File** | `src/test/java/com/ithelpdesk/tdd/ReopenCountEntityTest.java` |

### Red Phase

**Revision:** `da979ec`

The test instantiates a `ServiceRequest`, calls `incrementReopenCount()`, and asserts that `getReopenCount()` returns 1.

```
ReopenCountEntityTest > shouldTrackReopenCount() FAILED
    java.lang.NoSuchMethodError:
    com.ithelpdesk.model.ServiceRequest.incrementReopenCount()V

        at com.ithelpdesk.tdd.ReopenCountEntityTest
            .shouldTrackReopenCount(ReopenCountEntityTest.java:28)

1 test completed, 1 failed
```

**Why this demonstrates missing behavior:** The `ServiceRequest` entity had no `reopenCount` field, getter, setter, or increment method.

### Green Phase

**Revision:** `99f703e`

Added `reopenCount` field (default 0) to `ServiceRequest` with getter, setter, and `incrementReopenCount()` method. Added Flyway migration `V2__add_reopen_count.sql`.

```
ReopenCountEntityTest > shouldTrackReopenCount() PASSED
ReopenCountEntityTest > shouldStartAtZero() PASSED

2 tests completed, 0 failed
```

### Refactor

No refactoring needed.

---

## Cycle 5: Resolution Notes Controller Validation

| Field | Value |
|-------|-------|
| **Contributor** | Mehmet Usta (220315026) |
| **Requirement** | FR-14 — Controller-level validation for resolution notes |
| **Test File** | `src/test/java/com/ithelpdesk/tdd/ResolutionNotesControllerTest.java` |

### Red Phase

**Revision:** `da979ec`

The test sends a POST to `/requests/{id}/resolve` with an empty resolution notes field via MockMvc and asserts a 400 response or error message.

```
ResolutionNotesControllerTest > shouldRejectEmptyNotesAtController() FAILED
    java.lang.AssertionError: Status expected:<400> but was:<302>

        at com.ithelpdesk.tdd.ResolutionNotesControllerTest
            .shouldRejectEmptyNotesAtController(ResolutionNotesControllerTest.java:52)

1 test completed, 1 failed
```

**Why this demonstrates missing behavior:** The controller accepted the form submission and delegated to the service, which at that point also did not validate. The redirect (302) indicated successful processing.

### Green Phase

**Revision:** `99f703e`

The service-layer validation (from Cycle 1) now catches the empty notes and throws `IllegalStateException`. The controller's exception handler returns an appropriate error response.

```
ResolutionNotesControllerTest > shouldRejectEmptyNotesAtController() PASSED
ResolutionNotesControllerTest > shouldAcceptValidNotes() PASSED

2 tests completed, 0 failed
```

### Refactor

No refactoring needed — the controller delegates to the service, which handles validation.
