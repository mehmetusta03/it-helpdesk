package com.ithelpdesk.service;

import com.ithelpdesk.exception.InvalidTransitionException;
import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class ServiceRequestService {

    private final ServiceRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final SlaService slaService;
    private final StatusTransitionService transitionService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;
    private final Clock clock;

    public ServiceRequestService(ServiceRequestRepository requestRepository,
                                  UserRepository userRepository,
                                  SlaService slaService,
                                  StatusTransitionService transitionService,
                                  AuditLogService auditLogService,
                                  NotificationService notificationService,
                                  Clock clock) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.slaService = slaService;
        this.transitionService = transitionService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
        this.clock = clock;
    }

    // --- Create ---

    public ServiceRequest createRequest(String description, RequestCategory category,
                                         Priority priority, User requester) {
        ServiceRequest request = new ServiceRequest();
        request.setDescription(description);
        request.setCategory(category);
        request.setPriority(priority);
        request.setRequester(requester);
        request.setStatus(RequestStatus.OPEN);
        request.setSlaStatus(SlaStatus.ON_TRACK);

        LocalDateTime now = LocalDateTime.now(clock);
        request.setCreatedAt(now);
        request.setSlaDeadline(slaService.calculateDeadline(now, priority));
        request.setResponseDeadline(now.plus(priority.getResponseDuration()));

        ServiceRequest saved = requestRepository.save(request);

        auditLogService.log(AuditAction.REQUEST_CREATED, "ServiceRequest", saved.getId(),
                null, RequestStatus.OPEN.name(),
                "Request created with priority " + priority.name(), requester);

        return saved;
    }

    // --- Read ---

    public ServiceRequest getById(Long id) {
        return requestRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Service request not found: " + id));
    }

    /** Employees may open only their own requests; technicians and managers may open all of them. */
    public ServiceRequest getVisibleTo(Long id, User viewer) {
        ServiceRequest request = getById(id);
        if (!isVisibleTo(request, viewer)) {
            throw new UnauthorizedActionException("Bu talebi görüntüleme yetkiniz yok.");
        }
        return request;
    }

    private boolean isVisibleTo(ServiceRequest request, User viewer) {
        return viewer.getRole() != Role.EMPLOYEE
                || (request.getRequester() != null && request.getRequester().getId().equals(viewer.getId()));
    }

    public List<ServiceRequest> getAll() {
        return requestRepository.findAll();
    }

    public List<ServiceRequest> getByStatus(RequestStatus status) {
        return requestRepository.findByStatus(status);
    }

    public List<ServiceRequest> getByRequester(User requester) {
        return requestRepository.findByRequester(requester);
    }

    public List<ServiceRequest> getByAssignedTechnician(User technician) {
        return requestRepository.findByAssignedTechnician(technician);
    }

    public List<ServiceRequest> getByPriority(Priority priority) {
        return requestRepository.findByPriority(priority);
    }

    // --- Paginated Read ---

    public Page<ServiceRequest> getAllPaged(Pageable pageable) {
        return requestRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    public Page<ServiceRequest> getByRequesterPaged(User requester, Pageable pageable) {
        return requestRepository.findByRequesterOrderByCreatedAtDesc(requester, pageable);
    }

    public Page<ServiceRequest> getByAssignedTechnicianPaged(User technician, Pageable pageable) {
        return requestRepository.findByAssignedTechnicianOrderByCreatedAtDesc(technician, pageable);
    }

    public Page<ServiceRequest> getByFiltersPaged(RequestStatus status, Priority priority,
                                                   RequestCategory category, SlaStatus slaStatus,
                                                   Pageable pageable) {
        return requestRepository.findByFilters(status, priority, category, slaStatus, pageable);
    }

    // --- Status Transition ---

    public ServiceRequest changeStatus(Long requestId, RequestStatus newStatus, Role userRole, User performedBy) {
        ServiceRequest request = getById(requestId);
        RequestStatus oldStatus = request.getStatus();
        transitionService.validateTransition(oldStatus, newStatus, userRole);
        transitionService.validateActor(request, newStatus, performedBy);
        transitionService.validateConditions(request, newStatus);

        LocalDateTime now = LocalDateTime.now(clock);
        String details = "Status changed from " + oldStatus + " to " + newStatus;
        request.setStatus(newStatus);

        if (newStatus == RequestStatus.IN_PROGRESS) {
            request.recordResponse(now);
        }

        if (newStatus == RequestStatus.RESOLVED) {
            request.setResolvedAt(now);
            request.setSlaStatus(slaService.evaluateSlaStatus(request, now));
        }

        if (newStatus == RequestStatus.CLOSED) {
            request.setClosedAt(now);
        }

        if (newStatus == RequestStatus.REOPENED) {
            request.setReopenCount(request.getReopenCount() + 1);
            // The next solution needs its own note; the rejected one is kept in the audit log.
            if (request.getResolutionNotes() != null) {
                details += ". Previous resolution: " + request.getResolutionNotes();
            }
            request.setResolutionNotes(null);
            request.setResolvedAt(null);
            request.setClosedAt(null);
            request.setSlaStatus(SlaStatus.ON_TRACK);
        }

        ServiceRequest saved = requestRepository.save(request);

        AuditAction action = (newStatus == RequestStatus.REOPENED)
                ? AuditAction.REQUEST_REOPENED : AuditAction.STATUS_CHANGED;
        auditLogService.log(action, "ServiceRequest", saved.getId(),
                oldStatus.name(), newStatus.name(),
                details, performedBy);

        // Send notifications for status change
        notificationService.notifyStatusChange(saved, oldStatus, newStatus);

        return saved;
    }

    // --- Assignment ---

    public ServiceRequest assignTechnician(Long requestId, Long technicianId, Role managerRole, User manager) {
        transitionService.validateAssignment(managerRole);

        ServiceRequest request = getById(requestId);
        User technician = userRepository.findById(technicianId)
                .orElseThrow(() -> new IllegalArgumentException("Technician not found: " + technicianId));

        if (technician.getRole() != Role.TECHNICIAN) {
            throw new UnauthorizedActionException("User " + technician.getUsername() + " is not a technician");
        }

        String oldTechnician = request.getAssignedTechnician() != null
                ? request.getAssignedTechnician().getFullName() : "none";
        request.setAssignedTechnician(technician);
        ServiceRequest saved = requestRepository.save(request);

        auditLogService.log(AuditAction.TECHNICIAN_ASSIGNED, "ServiceRequest", saved.getId(),
                oldTechnician, technician.getFullName(),
                "Technician assigned: " + technician.getFullName(), manager);

        // Send notifications for assignment
        notificationService.notifyAssignment(saved, technician);

        return saved;
    }

    /** @deprecated Use assignTechnician(Long, Long, Role, User) instead */
    @Deprecated
    public ServiceRequest assignTechnician(Long requestId, Long technicianId, Role managerRole) {
        return assignTechnician(requestId, technicianId, managerRole, null);
    }

    // --- Update Resolution Notes ---

    public ServiceRequest addResolutionNotes(Long requestId, String notes, User author) {
        ServiceRequest request = getById(requestId);
        transitionService.validateWorker(request, author);
        if (notes == null || notes.isBlank()) {
            throw new IllegalArgumentException("Çözüm notu boş olamaz.");
        }
        request.setResolutionNotes(notes.strip());
        ServiceRequest saved = requestRepository.save(request);

        auditLogService.log(AuditAction.RESOLUTION_ADDED, "ServiceRequest", saved.getId(),
                null, null, saved.getResolutionNotes(), author);

        return saved;
    }

    // --- First Response ---

    public SlaStatus getResponseStatus(ServiceRequest request) {
        return slaService.evaluateResponseStatus(request, LocalDateTime.now(clock));
    }

    // --- SLA Refresh ---

    public void refreshSlaStatuses() {
        LocalDateTime now = LocalDateTime.now(clock);
        List<ServiceRequest> activeRequests = requestRepository.findByStatus(RequestStatus.OPEN);
        activeRequests.addAll(requestRepository.findByStatus(RequestStatus.IN_PROGRESS));
        activeRequests.addAll(requestRepository.findByStatus(RequestStatus.REOPENED));

        for (ServiceRequest request : activeRequests) {
            SlaStatus currentSla = slaService.evaluateSlaStatus(request, now);
            if (currentSla != null && currentSla != request.getSlaStatus()) {
                request.setSlaStatus(currentSla);
                requestRepository.save(request);
                if (currentSla == SlaStatus.AT_RISK) {
                    notificationService.notifySlaWarning(request);
                } else if (currentSla == SlaStatus.BREACHED) {
                    notificationService.notifySlaBreach(request);
                }
            }
        }
    }

    // --- Kanban Board Data ---

    public KanbanBoard getKanbanBoard(User viewer) {
        return new KanbanBoard(
                column(RequestStatus.OPEN, viewer),
                column(RequestStatus.REOPENED, viewer),
                column(RequestStatus.IN_PROGRESS, viewer),
                column(RequestStatus.RESOLVED, viewer),
                column(RequestStatus.CLOSED, viewer)
        );
    }

    private List<ServiceRequest> column(RequestStatus status, User viewer) {
        return requestRepository.findByStatus(status).stream()
                .filter(request -> isVisibleTo(request, viewer))
                .toList();
    }

    // --- Inner class for Kanban view ---

    public record KanbanBoard(
            List<ServiceRequest> open,
            List<ServiceRequest> reopened,
            List<ServiceRequest> inProgress,
            List<ServiceRequest> resolved,
            List<ServiceRequest> closed
    ) {}
}
