package com.ithelpdesk.service;

import com.ithelpdesk.exception.InvalidTransitionException;
import com.ithelpdesk.exception.UnauthorizedActionException;
import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import com.ithelpdesk.repository.UserRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class ServiceRequestService {

    private final ServiceRequestRepository requestRepository;
    private final UserRepository userRepository;
    private final SlaService slaService;
    private final StatusTransitionService transitionService;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public ServiceRequestService(ServiceRequestRepository requestRepository,
                                  UserRepository userRepository,
                                  SlaService slaService,
                                  StatusTransitionService transitionService,
                                  AuditLogService auditLogService,
                                  NotificationService notificationService) {
        this.requestRepository = requestRepository;
        this.userRepository = userRepository;
        this.slaService = slaService;
        this.transitionService = transitionService;
        this.auditLogService = auditLogService;
        this.notificationService = notificationService;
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

        LocalDateTime now = LocalDateTime.now();
        request.setSlaDeadline(slaService.calculateDeadline(now, priority));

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

    /** Returns the request only if the viewer may see it. */
    public ServiceRequest getVisibleTo(Long id, User viewer) {
        ServiceRequest request = getById(id);
        if (!transitionService.mayView(request, viewer)) {
            throw new UnauthorizedActionException("Bu talebi görüntüleyemezsiniz.");
        }
        return request;
    }

    /** Statuses the user may choose for this request now. */
    public List<RequestStatus> getAvailableTransitions(ServiceRequest request, User user) {
        return Arrays.stream(RequestStatus.values())
                .filter(target -> request.getStatus().canTransitionTo(target))
                .filter(target -> transitionService.mayMoveTo(request, target, user))
                .filter(target -> target != RequestStatus.REOPENED
                        || !transitionService.needsManagerToReopen(request, user))
                .toList();
    }

    /** Tells the requester why the request cannot be reopened, or null if there is nothing to tell. */
    public String getReopenHint(ServiceRequest request, User user) {
        return request.getStatus() == RequestStatus.RESOLVED
                && transitionService.mayMoveTo(request, RequestStatus.REOPENED, user)
                && transitionService.needsManagerToReopen(request, user) ? REOPEN_LIMIT_MESSAGE : null;
    }

    public boolean mayWriteResolution(ServiceRequest request, User user) {
        return transitionService.mayWriteResolution(request, user);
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

    public static final String REOPEN_LIMIT_MESSAGE = "Bu talep " + StatusTransitionService.REOPEN_LIMIT
            + " kez yeniden açıldı. Sorun sürüyorsa yalnızca yönetici yeniden açabilir.";

    public ServiceRequest changeStatus(Long requestId, RequestStatus newStatus, Role userRole, User performedBy) {
        return changeStatus(requestId, newStatus, userRole, performedBy, null);
    }

    public ServiceRequest changeStatus(Long requestId, RequestStatus newStatus, Role userRole,
                                       User performedBy, Long expectedVersion) {
        ServiceRequest request = getById(requestId);
        if (expectedVersion != null && expectedVersion != request.getVersion()) {
            // Check the actor before reporting a conflict on a request they cannot change.
            transitionService.validateActor(request, newStatus, performedBy);
            throw new ObjectOptimisticLockingFailureException(ServiceRequest.class, requestId);
        }
        RequestStatus oldStatus = request.getStatus();
        transitionService.validateTransition(oldStatus, newStatus, userRole);
        transitionService.validateActor(request, newStatus, performedBy);

        // Enforce resolution notes before resolving
        if (newStatus == RequestStatus.RESOLVED) {
            if (request.getResolutionNotes() == null || request.getResolutionNotes().isBlank()) {
                throw new InvalidTransitionException(
                        "Resolution notes are required before resolving a request");
            }
        }

        // After the limit only a manager may reopen the request
        if (newStatus == RequestStatus.REOPENED) {
            if (transitionService.needsManagerToReopen(request, performedBy)) {
                throw new InvalidTransitionException(REOPEN_LIMIT_MESSAGE);
            }
        }

        request.setStatus(newStatus);

        if (newStatus == RequestStatus.RESOLVED) {
            request.setResolvedAt(LocalDateTime.now());
            SlaStatus finalSla = slaService.evaluateSlaStatus(request, LocalDateTime.now());
            recordBreach(request, finalSla);
            request.setSlaStatus(finalSla);
        }

        if (newStatus == RequestStatus.CLOSED) {
            request.setClosedAt(LocalDateTime.now());
        }

        if (newStatus == RequestStatus.REOPENED) {
            request.incrementReopenCount();
            request.setResolvedAt(null);
            request.setClosedAt(null);
            request.setSlaStatus(SlaStatus.ON_TRACK);
        }

        ServiceRequest saved = requestRepository.save(request);

        AuditAction action = (newStatus == RequestStatus.REOPENED)
                ? AuditAction.REQUEST_REOPENED : AuditAction.STATUS_CHANGED;
        auditLogService.log(action, "ServiceRequest", saved.getId(),
                oldStatus.name(), newStatus.name(),
                "Status changed from " + oldStatus + " to " + newStatus, performedBy);

        // Send notifications for status change
        notificationService.notifyStatusChange(saved, oldStatus, newStatus);

        return saved;
    }

    /** @deprecated Use changeStatus(Long, RequestStatus, Role, User) instead */
    @Deprecated
    public ServiceRequest changeStatus(Long requestId, RequestStatus newStatus, Role userRole) {
        return changeStatus(requestId, newStatus, userRole, null);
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

    // --- Priority ---

    /** A manager changes the priority and decides whether the SLA time goes on or starts again. */
    public ServiceRequest changePriority(Long requestId, Priority newPriority, DeadlineChoice deadlineChoice,
                                         User manager) {
        if (manager.getRole() != Role.MANAGER) {
            throw new UnauthorizedActionException("Önceliği yalnızca yönetici değiştirebilir.");
        }
        ServiceRequest request = getById(requestId);
        if (request.getStatus() == RequestStatus.RESOLVED || request.getStatus() == RequestStatus.CLOSED) {
            throw new InvalidTransitionException("Çözülmüş veya kapanmış talebin önceliği değiştirilemez.");
        }
        Priority oldPriority = request.getPriority();
        if (oldPriority == newPriority) {
            throw new IllegalArgumentException("Talep zaten bu öncelikte.");
        }

        String details = "deadline kept";
        request.setPriority(newPriority);
        if (deadlineChoice == DeadlineChoice.RESTART) {
            // The old deadline and status stay visible in the audit log, so a breach cannot disappear.
            details = "SLA restarted; previous deadline "
                    + request.getSlaDeadline().truncatedTo(ChronoUnit.MINUTES) + ", status " + request.getSlaStatus();
            LocalDateTime now = LocalDateTime.now();
            recordBreach(request, slaService.evaluateSlaStatus(request, now));
            request.setSlaStartedAt(now);
            request.setSlaDeadline(slaService.calculateDeadline(now, newPriority));
            request.setSlaStatus(slaService.evaluateSlaStatus(request, now));
        }
        ServiceRequest saved = requestRepository.save(request);
        auditLogService.log(AuditAction.PRIORITY_CHANGED, "ServiceRequest", saved.getId(),
                oldPriority.name(), newPriority.name(), details, manager);
        return saved;
    }

    // --- Update Resolution Notes ---

    public ServiceRequest addResolutionNotes(Long requestId, String notes, User author) {
        ServiceRequest request = getById(requestId);
        if (!transitionService.mayWriteResolution(request, author)) {
            throw new UnauthorizedActionException("Çözüm notu ekleme yetkiniz yok.");
        }
        request.setResolutionNotes(notes);
        return requestRepository.save(request);
    }

    // --- SLA Refresh ---

    public void refreshSlaStatuses() {
        LocalDateTime now = LocalDateTime.now();
        List<ServiceRequest> activeRequests = requestRepository.findByStatus(RequestStatus.OPEN);
        activeRequests.addAll(requestRepository.findByStatus(RequestStatus.IN_PROGRESS));
        activeRequests.addAll(requestRepository.findByStatus(RequestStatus.REOPENED));

        for (ServiceRequest request : activeRequests) {
            SlaStatus currentSla = slaService.evaluateSlaStatus(request, now);
            if (currentSla != null && currentSla != request.getSlaStatus()) {
                recordBreach(request, currentSla);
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

    /**
     * Writes a missed deadline to the audit log. Call it before the new SLA status is set.
     * The same request with the same deadline is the same breach, also after a reopening, and is written once.
     */
    private void recordBreach(ServiceRequest request, SlaStatus newSla) {
        SlaStatus oldSla = request.getSlaStatus();
        if (newSla != SlaStatus.BREACHED || oldSla == SlaStatus.BREACHED || request.getSlaDeadline() == null) {
            return;
        }
        String details = "Missed deadline " + request.getSlaDeadline().truncatedTo(ChronoUnit.MINUTES);
        boolean alreadyWritten = auditLogService.getLogsForEntity("ServiceRequest", request.getId()).stream()
                .anyMatch(log -> log.getAction() == AuditAction.SLA_BREACHED && details.equals(log.getDetails()));
        if (!alreadyWritten) {
            auditLogService.log(AuditAction.SLA_BREACHED, "ServiceRequest", request.getId(),
                    oldSla != null ? oldSla.name() : null, newSla.name(), details, null);
        }
    }

    // --- Kanban Board Data ---

    public KanbanBoard getKanbanBoard() {
        return new KanbanBoard(
                requestRepository.findByStatus(RequestStatus.OPEN),
                requestRepository.findByStatus(RequestStatus.REOPENED),
                requestRepository.findByStatus(RequestStatus.IN_PROGRESS),
                requestRepository.findByStatus(RequestStatus.RESOLVED),
                requestRepository.findByStatus(RequestStatus.CLOSED)
        );
    }

    /** The board as the user may see it: employees get only their own requests. */
    public KanbanBoard getKanbanBoard(User viewer) {
        if (viewer.getRole() != Role.EMPLOYEE) {
            return getKanbanBoard();
        }
        Map<RequestStatus, List<ServiceRequest>> own = requestRepository.findByRequester(viewer).stream()
                .collect(Collectors.groupingBy(ServiceRequest::getStatus));
        return new KanbanBoard(
                own.getOrDefault(RequestStatus.OPEN, List.of()),
                own.getOrDefault(RequestStatus.REOPENED, List.of()),
                own.getOrDefault(RequestStatus.IN_PROGRESS, List.of()),
                own.getOrDefault(RequestStatus.RESOLVED, List.of()),
                own.getOrDefault(RequestStatus.CLOSED, List.of())
        );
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
