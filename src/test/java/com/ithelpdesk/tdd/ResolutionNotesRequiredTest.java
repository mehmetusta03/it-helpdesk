package com.ithelpdesk.tdd;

import com.ithelpdesk.exception.InvalidTransitionException;
import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import com.ithelpdesk.service.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * TDD Cycle #1 — Resolution Notes Required (Mehmet Usta)
 *
 * RED:   Test expects resolving without notes to throw InvalidTransitionException
 * GREEN: ServiceRequestService.changeStatus enforces non-blank resolutionNotes before RESOLVED
 * REFACTOR: Extract MAX_REOPEN_COUNT constant, clean up validation ordering
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TDD #1: Resolution notes must be provided before resolving")
class ResolutionNotesRequiredTest {

    @Mock private ServiceRequestRepository requestRepo;
    @Mock private UserRepository userRepo;
    @Mock private SlaService slaService;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;

    private ServiceRequestService service;
    private StatusTransitionService transitionService;

    private User actor;

    @BeforeEach
    void setUp() {
        actor = new User("actor", "pass", "Test Actor", Role.TECHNICIAN);
        actor.setId(1L);
        transitionService = new StatusTransitionService();
        service = new ServiceRequestService(requestRepo, userRepo, slaService,
                transitionService, auditLogService, notificationService, Clock.systemDefaultZone());
    }

    private ServiceRequest inProgressRequest() {
        ServiceRequest req = new ServiceRequest();
        req.setId(1L);
        req.setStatus(RequestStatus.IN_PROGRESS);
        req.setPriority(Priority.MEDIUM);
        req.setDescription("Printer not working");
        req.setCategory(RequestCategory.HARDWARE);
        req.setSlaDeadline(LocalDateTime.now().plusHours(24));
        req.setAssignedTechnician(actor);
        return req;
    }

    @Test
    @DisplayName("RED → Resolving without resolution notes should throw")
    void resolvingWithoutNotes_shouldThrow() {
        ServiceRequest req = inProgressRequest();
        req.setResolutionNotes(null);
        when(requestRepo.findById(1L)).thenReturn(Optional.of(req));

        assertThrows(InvalidTransitionException.class, () ->
                service.changeStatus(1L, RequestStatus.RESOLVED, Role.TECHNICIAN, actor));
    }

    @Test
    @DisplayName("RED → Resolving with blank resolution notes should throw")
    void resolvingWithBlankNotes_shouldThrow() {
        ServiceRequest req = inProgressRequest();
        req.setResolutionNotes("   ");
        when(requestRepo.findById(1L)).thenReturn(Optional.of(req));

        assertThrows(InvalidTransitionException.class, () ->
                service.changeStatus(1L, RequestStatus.RESOLVED, Role.TECHNICIAN, actor));
    }

    @Test
    @DisplayName("GREEN → Resolving with valid resolution notes should succeed")
    void resolvingWithNotes_shouldSucceed() {
        ServiceRequest req = inProgressRequest();
        req.setResolutionNotes("Replaced toner cartridge, test page printed successfully.");
        when(requestRepo.findById(1L)).thenReturn(Optional.of(req));
        when(requestRepo.save(any())).thenAnswer(i -> i.getArgument(0));
        when(slaService.evaluateSlaStatus(any(), any())).thenReturn(SlaStatus.MET);

        ServiceRequest result = service.changeStatus(1L, RequestStatus.RESOLVED, Role.TECHNICIAN, actor);

        assertEquals(RequestStatus.RESOLVED, result.getStatus());
        assertNotNull(result.getResolvedAt());
    }
}
