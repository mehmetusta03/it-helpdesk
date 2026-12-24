package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("SlaService - Deadline Calculation and Status Evaluation")
class SlaServiceTest {

    private SlaService slaService;
    private LocalDateTime baseTime;

    @BeforeEach
    void setUp() {
        slaService = new SlaService();
        baseTime = LocalDateTime.of(2026, 11, 26, 9, 0);
    }

    // --- Deadline calculation tests (SR-07) ---

    @Test
    @DisplayName("Critical priority → deadline = creation + 4 hours")
    void criticalPriority_deadlineIs4Hours() {
        LocalDateTime deadline = slaService.calculateDeadline(baseTime, Priority.CRITICAL);
        assertEquals(baseTime.plusHours(4), deadline);
    }

    @Test
    @DisplayName("High priority → deadline = creation + 8 hours")
    void highPriority_deadlineIs8Hours() {
        LocalDateTime deadline = slaService.calculateDeadline(baseTime, Priority.HIGH);
        assertEquals(baseTime.plusHours(8), deadline);
    }

    @Test
    @DisplayName("Medium priority → deadline = creation + 24 hours")
    void mediumPriority_deadlineIs24Hours() {
        LocalDateTime deadline = slaService.calculateDeadline(baseTime, Priority.MEDIUM);
        assertEquals(baseTime.plusHours(24), deadline);
    }

    @Test
    @DisplayName("Low priority → deadline = creation + 72 hours")
    void lowPriority_deadlineIs72Hours() {
        LocalDateTime deadline = slaService.calculateDeadline(baseTime, Priority.LOW);
        assertEquals(baseTime.plusHours(72), deadline);
    }

    @Test
    @DisplayName("Null createdAt throws IllegalArgumentException")
    void nullCreatedAt_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> slaService.calculateDeadline(null, Priority.HIGH));
    }

    @Test
    @DisplayName("Null priority throws IllegalArgumentException")
    void nullPriority_throwsException() {
        assertThrows(IllegalArgumentException.class,
                () -> slaService.calculateDeadline(baseTime, null));
    }

    // --- SLA status evaluation tests (SR-08, SR-09) ---

    @Test
    @DisplayName("At 74% elapsed → ON_TRACK (below threshold)")
    void at74Percent_isOnTrack() {
        ServiceRequest request = createRequestWithSla(Priority.MEDIUM); // 24h SLA
        // 74% of 24h = 17.76h ≈ 17h 46m
        LocalDateTime now = baseTime.plusHours(17).plusMinutes(45);
        assertEquals(SlaStatus.ON_TRACK, slaService.evaluateSlaStatus(request, now));
    }

    @Test
    @DisplayName("At 76% elapsed → AT_RISK")
    void at76Percent_isAtRisk() {
        ServiceRequest request = createRequestWithSla(Priority.MEDIUM); // 24h SLA
        // 76% of 24h = 18.24h ≈ 18h 15m
        LocalDateTime now = baseTime.plusHours(18).plusMinutes(15);
        assertEquals(SlaStatus.AT_RISK, slaService.evaluateSlaStatus(request, now));
    }

    @Test
    @DisplayName("At exactly 75% elapsed → AT_RISK")
    void atExactly75Percent_isAtRisk() {
        ServiceRequest request = createRequestWithSla(Priority.CRITICAL); // 4h SLA
        // 75% of 4h = 3h
        LocalDateTime now = baseTime.plusHours(3);
        assertEquals(SlaStatus.AT_RISK, slaService.evaluateSlaStatus(request, now));
    }

    @Test
    @DisplayName("At 100% elapsed → BREACHED")
    void at100Percent_isBreached() {
        ServiceRequest request = createRequestWithSla(Priority.MEDIUM); // 24h SLA
        LocalDateTime now = baseTime.plusHours(24);
        assertEquals(SlaStatus.BREACHED, slaService.evaluateSlaStatus(request, now));
    }

    @Test
    @DisplayName("Resolved before deadline → MET")
    void resolvedBeforeDeadline_isMet() {
        ServiceRequest request = createRequestWithSla(Priority.HIGH); // 8h SLA
        request.setStatus(RequestStatus.RESOLVED);
        request.setResolvedAt(baseTime.plusHours(6)); // resolved at 75% = within SLA
        LocalDateTime now = baseTime.plusHours(10);
        assertEquals(SlaStatus.MET, slaService.evaluateSlaStatus(request, now));
    }

    @Test
    @DisplayName("Resolved after deadline → BREACHED")
    void resolvedAfterDeadline_isBreached() {
        ServiceRequest request = createRequestWithSla(Priority.CRITICAL); // 4h SLA
        request.setStatus(RequestStatus.RESOLVED);
        request.setResolvedAt(baseTime.plusHours(5)); // resolved after deadline
        LocalDateTime now = baseTime.plusHours(6);
        assertEquals(SlaStatus.BREACHED, slaService.evaluateSlaStatus(request, now));
    }

    @Test
    void missingPriorityOrDeadlineLeavesSlaUnevaluated() {
        ServiceRequest request = createRequestWithSla(Priority.HIGH);
        request.setPriority(null);
        assertNull(slaService.evaluateSlaStatus(request, baseTime));
        request.setPriority(Priority.HIGH);
        request.setSlaDeadline(null);
        assertNull(slaService.evaluateSlaStatus(request, baseTime));
    }

    @Test
    void closedRequestUsesResolutionTimeAndPreservesPreviousStatusIfTimeIsMissing() {
        ServiceRequest request = createRequestWithSla(Priority.HIGH);
        request.setStatus(RequestStatus.CLOSED);
        request.setSlaStatus(SlaStatus.AT_RISK);
        LocalDateTime later = request.getSlaDeadline().plusDays(1);
        assertEquals(SlaStatus.AT_RISK, slaService.evaluateSlaStatus(request, later));

        request.setResolvedAt(request.getSlaDeadline());
        assertEquals(SlaStatus.MET, slaService.evaluateSlaStatus(request, later));
        request.setResolvedAt(request.getSlaDeadline().plusSeconds(1));
        assertEquals(SlaStatus.BREACHED, slaService.evaluateSlaStatus(request, later));
    }

    // --- Helper ---

    private ServiceRequest createRequestWithSla(Priority priority) {
        ServiceRequest request = new ServiceRequest();
        request.setCreatedAt(baseTime);
        request.setPriority(priority);
        request.setSlaDeadline(slaService.calculateDeadline(baseTime, priority));
        request.setStatus(RequestStatus.IN_PROGRESS);
        return request;
    }
}
