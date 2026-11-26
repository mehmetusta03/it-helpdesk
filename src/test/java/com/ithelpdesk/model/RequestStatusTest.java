package com.ithelpdesk.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("RequestStatus - Valid and Invalid Transitions")
class RequestStatusTest {

    // --- Valid transitions ---

    @Test
    @DisplayName("OPEN → IN_PROGRESS is valid")
    void openToInProgress_isValid() {
        assertTrue(RequestStatus.OPEN.canTransitionTo(RequestStatus.IN_PROGRESS));
    }

    @Test
    @DisplayName("IN_PROGRESS → RESOLVED is valid")
    void inProgressToResolved_isValid() {
        assertTrue(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.RESOLVED));
    }

    @Test
    @DisplayName("RESOLVED → CLOSED is valid")
    void resolvedToClosed_isValid() {
        assertTrue(RequestStatus.RESOLVED.canTransitionTo(RequestStatus.CLOSED));
    }

    @Test
    @DisplayName("RESOLVED → REOPENED is valid")
    void resolvedToReopened_isValid() {
        assertTrue(RequestStatus.RESOLVED.canTransitionTo(RequestStatus.REOPENED));
    }

    @Test
    @DisplayName("REOPENED → IN_PROGRESS is valid")
    void reopenedToInProgress_isValid() {
        assertTrue(RequestStatus.REOPENED.canTransitionTo(RequestStatus.IN_PROGRESS));
    }

    // --- Invalid transitions ---

    @Test
    @DisplayName("OPEN → CLOSED is invalid (skips states)")
    void openToClosed_isInvalid() {
        assertFalse(RequestStatus.OPEN.canTransitionTo(RequestStatus.CLOSED));
    }

    @Test
    @DisplayName("OPEN → RESOLVED is invalid (skips IN_PROGRESS)")
    void openToResolved_isInvalid() {
        assertFalse(RequestStatus.OPEN.canTransitionTo(RequestStatus.RESOLVED));
    }

    @Test
    @DisplayName("IN_PROGRESS → OPEN is invalid (backward)")
    void inProgressToOpen_isInvalid() {
        assertFalse(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.OPEN));
    }

    @Test
    @DisplayName("CLOSED → any state is invalid (terminal)")
    void closedToAny_isInvalid() {
        for (RequestStatus target : RequestStatus.values()) {
            assertFalse(RequestStatus.CLOSED.canTransitionTo(target),
                    "CLOSED should not transition to " + target);
        }
    }

    @Test
    @DisplayName("IN_PROGRESS → CLOSED is invalid (skips RESOLVED)")
    void inProgressToClosed_isInvalid() {
        assertFalse(RequestStatus.IN_PROGRESS.canTransitionTo(RequestStatus.CLOSED));
    }
}
