package com.ithelpdesk.service;

import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("ServiceRequestService - Business Logic")
class ServiceRequestServiceTest {

    @Mock private ServiceRequestRepository requestRepository;
    @Mock private UserRepository userRepository;
    @Mock private SlaService slaService;
    @Mock private StatusTransitionService transitionService;
    @Mock private AuditLogService auditLogService;
    @Mock private NotificationService notificationService;
    @Spy private Clock clock = Clock.systemDefaultZone();

    @InjectMocks
    private ServiceRequestService service;

    private User employee;
    private User technician;
    private User manager;

    @BeforeEach
    void setUp() {
        employee = new User();
        employee.setId(1L);
        employee.setUsername("ahmet");
        employee.setFullName("Ahmet Yılmaz");
        employee.setRole(Role.EMPLOYEE);

        technician = new User();
        technician.setId(2L);
        technician.setUsername("elif");
        technician.setFullName("Elif Demir");
        technician.setRole(Role.TECHNICIAN);

        manager = new User();
        manager.setId(3L);
        manager.setUsername("zeynep");
        manager.setFullName("Zeynep Kaya");
        manager.setRole(Role.MANAGER);
    }

    @Test
    void refreshNotifiesOnlyOnSlaTransitions() {
        ServiceRequest request = new ServiceRequest();
        request.setSlaStatus(SlaStatus.ON_TRACK);
        when(requestRepository.findByStatus(RequestStatus.OPEN))
                .thenReturn(new java.util.ArrayList<>(List.of(request)));
        when(slaService.evaluateSlaStatus(eq(request), any()))
                .thenReturn(SlaStatus.AT_RISK, SlaStatus.AT_RISK, SlaStatus.BREACHED, SlaStatus.BREACHED);

        for (int i = 0; i < 4; i++) {
            service.refreshSlaStatuses();
        }
        verify(notificationService).notifySlaWarning(request);
        verify(notificationService).notifySlaBreach(request);
        verify(requestRepository, times(2)).save(request);
    }

    // --- Create ---

    @Test
    @DisplayName("createRequest sets defaults and calculates SLA deadline")
    void createRequest_setsDefaults() {
        LocalDateTime deadline = LocalDateTime.now().plusHours(24);
        when(slaService.calculateDeadline(any(), eq(Priority.MEDIUM))).thenReturn(deadline);
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ServiceRequest result = service.createRequest("Printer broken", RequestCategory.HARDWARE,
                Priority.MEDIUM, employee);

        assertEquals(RequestStatus.OPEN, result.getStatus());
        assertEquals(SlaStatus.ON_TRACK, result.getSlaStatus());
        assertEquals(deadline, result.getSlaDeadline());
        assertEquals(employee, result.getRequester());
        verify(requestRepository).save(any());
    }

    // --- Status Transition ---

    @Test
    @DisplayName("changeStatus to RESOLVED sets resolvedAt and evaluates SLA")
    void changeStatus_toResolved_setTimestampAndSla() {
        ServiceRequest request = new ServiceRequest();
        request.setId(1L);
        request.setStatus(RequestStatus.IN_PROGRESS);
        request.setSlaDeadline(LocalDateTime.now().plusHours(4));
        request.setResolutionNotes("Fixed the issue");

        when(requestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(slaService.evaluateSlaStatus(any(), any())).thenReturn(SlaStatus.MET);
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ServiceRequest result = service.changeStatus(1L, RequestStatus.RESOLVED, Role.TECHNICIAN, technician);

        assertEquals(RequestStatus.RESOLVED, result.getStatus());
        assertNotNull(result.getResolvedAt());
        assertEquals(SlaStatus.MET, result.getSlaStatus());
    }

    @Test
    @DisplayName("changeStatus to CLOSED sets closedAt")
    void changeStatus_toClosed_setsClosedAt() {
        ServiceRequest request = new ServiceRequest();
        request.setId(1L);
        request.setStatus(RequestStatus.RESOLVED);

        when(requestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ServiceRequest result = service.changeStatus(1L, RequestStatus.CLOSED, Role.EMPLOYEE, employee);

        assertEquals(RequestStatus.CLOSED, result.getStatus());
        assertNotNull(result.getClosedAt());
    }

    @Test
    @DisplayName("changeStatus to REOPENED clears resolvedAt and resets SLA")
    void changeStatus_toReopened_clearsTimestamps() {
        ServiceRequest request = new ServiceRequest();
        request.setId(1L);
        request.setStatus(RequestStatus.RESOLVED);
        request.setResolvedAt(LocalDateTime.now());

        when(requestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ServiceRequest result = service.changeStatus(1L, RequestStatus.REOPENED, Role.MANAGER, manager);

        assertNull(result.getResolvedAt());
        assertNull(result.getClosedAt());
        assertEquals(SlaStatus.ON_TRACK, result.getSlaStatus());
    }

    // --- Assignment ---

    @Test
    @DisplayName("assignTechnician by manager succeeds")
    void assignTechnician_byManager_succeeds() {
        ServiceRequest request = new ServiceRequest();
        request.setId(1L);

        when(requestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(userRepository.findById(2L)).thenReturn(Optional.of(technician));
        when(requestRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        ServiceRequest result = service.assignTechnician(1L, 2L, Role.MANAGER);

        assertEquals(technician, result.getAssignedTechnician());
    }

    @Test
    @DisplayName("assignTechnician rejects non-technician user")
    void assignTechnician_nonTechnician_throws() {
        ServiceRequest request = new ServiceRequest();
        request.setId(1L);

        when(requestRepository.findById(1L)).thenReturn(Optional.of(request));
        when(userRepository.findById(1L)).thenReturn(Optional.of(employee));

        assertThrows(UnauthorizedActionException.class, () ->
                service.assignTechnician(1L, 1L, Role.MANAGER));
    }

    // --- Kanban Board ---

    @Test
    @DisplayName("getKanbanBoard returns grouped requests")
    void getKanbanBoard_returnsGrouped() {
        when(requestRepository.findByStatus(RequestStatus.OPEN)).thenReturn(List.of(new ServiceRequest()));
        ServiceRequest reopened = new ServiceRequest();
        reopened.setStatus(RequestStatus.REOPENED);
        when(requestRepository.findByStatus(RequestStatus.REOPENED)).thenReturn(List.of(reopened));
        when(requestRepository.findByStatus(RequestStatus.IN_PROGRESS)).thenReturn(List.of());
        when(requestRepository.findByStatus(RequestStatus.RESOLVED)).thenReturn(List.of());
        when(requestRepository.findByStatus(RequestStatus.CLOSED)).thenReturn(List.of());

        ServiceRequestService.KanbanBoard board = service.getKanbanBoard(manager);

        assertEquals(1, board.open().size());
        assertEquals(List.of(reopened), board.reopened());
        assertEquals(0, board.inProgress().size());
    }

    // --- Not Found ---

    @Test
    @DisplayName("getById throws for non-existent request")
    void getById_notFound_throws() {
        when(requestRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(IllegalArgumentException.class, () -> service.getById(999L));
    }
}
