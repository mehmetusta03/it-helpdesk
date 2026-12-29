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
 * TDD Cycle #2 — Reopen Limit Enforcement (Burakhan Gültoplar)
 *
 * RED:   Test expects reopening a request beyond the limit to throw InvalidTransitionException
 * GREEN: ServiceRequestService.changeStatus checks reopenCount >= MAX_REOPEN_COUNT
 * REFACTOR: Use incrementReopenCount() helper method on entity
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("TDD #2: Request reopen limit (max 3)")
class ReopenLimitTest {

    @Mock private ServiceRequestRepository requestRepo;
    @Mock private UserRepository userRepo;
    @Mock private SlaService slaService;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;

    private ServiceRequestService service;

    private User actor;

    @BeforeEach
    void setUp() {
        actor = new User("actor", "pass", "Test Actor", Role.EMPLOYEE);
        actor.setId(1L);
        StatusTransitionService transitionService = new StatusTransitionService();
        service = new ServiceRequestService(requestRepo, userRepo, slaService,
                transitionService, auditLogService, notificationService, Clock.systemDefaultZone());
    }

    private ServiceRequest resolvedRequest(int reopenCount) {
        ServiceRequest req = new ServiceRequest();
        req.setId(2L);
        req.setStatus(RequestStatus.RESOLVED);
        req.setPriority(Priority.HIGH);
        req.setDescription("VPN connection issue");
        req.setCategory(RequestCategory.NETWORK);
        req.setSlaDeadline(LocalDateTime.now().plusHours(8));
        req.setReopenCount(reopenCount);
        req.setRequester(actor);
        return req;
    }

    @Test
    @DisplayName("RED → Reopening a request at max reopen count (3) should throw")
    void reopeningAtMaxCount_shouldThrow() {
        ServiceRequest req = resolvedRequest(3);
        when(requestRepo.findById(2L)).thenReturn(Optional.of(req));

        InvalidTransitionException ex = assertThrows(InvalidTransitionException.class, () ->
                service.changeStatus(2L, RequestStatus.REOPENED, Role.EMPLOYEE, actor));

        assertTrue(ex.getMessage().contains("Maximum reopen limit reached"));
    }

    @Test
    @DisplayName("GREEN → Reopening a request below the limit should succeed and increment counter")
    void reopeningBelowLimit_shouldSucceedAndIncrement() {
        ServiceRequest req = resolvedRequest(2);
        when(requestRepo.findById(2L)).thenReturn(Optional.of(req));
        when(requestRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        ServiceRequest result = service.changeStatus(2L, RequestStatus.REOPENED, Role.EMPLOYEE, actor);

        assertEquals(RequestStatus.REOPENED, result.getStatus());
        assertEquals(3, result.getReopenCount());
    }

    @Test
    @DisplayName("GREEN → First reopen should succeed with count 1")
    void firstReopen_shouldSetCountTo1() {
        ServiceRequest req = resolvedRequest(0);
        when(requestRepo.findById(2L)).thenReturn(Optional.of(req));
        when(requestRepo.save(any())).thenAnswer(i -> i.getArgument(0));

        ServiceRequest result = service.changeStatus(2L, RequestStatus.REOPENED, Role.EMPLOYEE, actor);

        assertEquals(1, result.getReopenCount());
    }
}
