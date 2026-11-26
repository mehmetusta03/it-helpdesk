package com.ithelpdesk.service;

import com.ithelpdesk.exception.InvalidTransitionException;
import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("StatusTransitionService - Transition Validation and Authorization")
class StatusTransitionServiceTest {

    private StatusTransitionService transitionService;

    @BeforeEach
    void setUp() {
        transitionService = new StatusTransitionService();
    }

    // --- Valid transitions with proper roles ---

    @Test
    @DisplayName("Technician: OPEN → IN_PROGRESS is allowed")
    void technician_openToInProgress_allowed() {
        assertDoesNotThrow(() ->
                transitionService.validateTransition(RequestStatus.OPEN, RequestStatus.IN_PROGRESS, Role.TECHNICIAN));
    }

    @Test
    @DisplayName("Technician: IN_PROGRESS → RESOLVED is allowed")
    void technician_inProgressToResolved_allowed() {
        assertDoesNotThrow(() ->
                transitionService.validateTransition(RequestStatus.IN_PROGRESS, RequestStatus.RESOLVED, Role.TECHNICIAN));
    }

    @Test
    @DisplayName("Manager: OPEN → IN_PROGRESS is allowed")
    void manager_openToInProgress_allowed() {
        assertDoesNotThrow(() ->
                transitionService.validateTransition(RequestStatus.OPEN, RequestStatus.IN_PROGRESS, Role.MANAGER));
    }

    // --- Invalid transitions ---

    @Test
    @DisplayName("OPEN → CLOSED throws InvalidTransitionException")
    void openToClosed_throwsInvalidTransition() {
        assertThrows(InvalidTransitionException.class, () ->
                transitionService.validateTransition(RequestStatus.OPEN, RequestStatus.CLOSED, Role.MANAGER));
    }

    @Test
    @DisplayName("IN_PROGRESS → OPEN throws InvalidTransitionException")
    void inProgressToOpen_throwsInvalidTransition() {
        assertThrows(InvalidTransitionException.class, () ->
                transitionService.validateTransition(RequestStatus.IN_PROGRESS, RequestStatus.OPEN, Role.TECHNICIAN));
    }

    // --- Authorization failures ---

    @Test
    @DisplayName("Employee: OPEN → IN_PROGRESS throws UnauthorizedActionException")
    void employee_openToInProgress_unauthorized() {
        assertThrows(UnauthorizedActionException.class, () ->
                transitionService.validateTransition(RequestStatus.OPEN, RequestStatus.IN_PROGRESS, Role.EMPLOYEE));
    }

    @Test
    @DisplayName("Employee: IN_PROGRESS → RESOLVED throws UnauthorizedActionException")
    void employee_inProgressToResolved_unauthorized() {
        assertThrows(UnauthorizedActionException.class, () ->
                transitionService.validateTransition(RequestStatus.IN_PROGRESS, RequestStatus.RESOLVED, Role.EMPLOYEE));
    }

    @Test
    @DisplayName("Employee: RESOLVED → CLOSED is allowed (confirmation)")
    void employee_resolvedToClosed_allowed() {
        assertDoesNotThrow(() ->
                transitionService.validateTransition(RequestStatus.RESOLVED, RequestStatus.CLOSED, Role.EMPLOYEE));
    }

    // --- Assignment authorization ---

    @Test
    @DisplayName("Manager can assign technicians")
    void manager_canAssign() {
        assertDoesNotThrow(() -> transitionService.validateAssignment(Role.MANAGER));
    }

    @Test
    @DisplayName("Technician cannot assign → throws UnauthorizedActionException")
    void technician_cannotAssign() {
        assertThrows(UnauthorizedActionException.class, () ->
                transitionService.validateAssignment(Role.TECHNICIAN));
    }

    @Test
    @DisplayName("Employee cannot assign → throws UnauthorizedActionException")
    void employee_cannotAssign() {
        assertThrows(UnauthorizedActionException.class, () ->
                transitionService.validateAssignment(Role.EMPLOYEE));
    }
}
