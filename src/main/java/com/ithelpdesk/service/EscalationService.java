package com.ithelpdesk.service;

import com.ithelpdesk.model.*;
import com.ithelpdesk.repository.ServiceRequestRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Priority-based escalation policy (Change Challenge from the project guide).
 *
 * Escalation rules:
 * - If a request is AT_RISK and has no technician → auto-escalate priority
 * - If SLA is BREACHED → escalate to next priority level
 * - CRITICAL requests that breach SLA → flag for manager attention
 * - Escalation is logged in the audit trail
 */
@Service
@Transactional
public class EscalationService {

    private final ServiceRequestRepository requestRepository;
    private final AuditLogService auditLogService;
    private final NotificationService notificationService;

    public EscalationService(ServiceRequestRepository requestRepository,
                              AuditLogService auditLogService, NotificationService notificationService) {
        this.notificationService = notificationService;
        this.requestRepository = requestRepository;
        this.auditLogService = auditLogService;
    }

    /**
     * Escalate a request's priority to the next higher level.
     * LOW → MEDIUM → HIGH → CRITICAL (CRITICAL stays CRITICAL)
     */
    public Priority getEscalatedPriority(Priority current) {
        return switch (current) {
            case LOW -> Priority.MEDIUM;
            case MEDIUM -> Priority.HIGH;
            case HIGH, CRITICAL -> Priority.CRITICAL;
        };
    }

    /**
     * Check if a request should be escalated based on SLA status.
     * Returns true if escalation was performed.
     */
    public boolean checkAndEscalate(ServiceRequest request, User systemUser) {
        if (request.getStatus() == RequestStatus.CLOSED ||
            request.getStatus() == RequestStatus.RESOLVED) {
            return false;
        }

        boolean escalated = false;

        // Rule 1: AT_RISK with no assigned technician → escalate
        if (request.getSlaStatus() == SlaStatus.AT_RISK &&
            request.getAssignedTechnician() == null) {
            escalated = escalatePriority(request, systemUser,
                    "SLA at risk with no assigned technician");
        }

        // Rule 2: BREACHED → escalate
        if (request.getSlaStatus() == SlaStatus.BREACHED) {
            Priority oldPriority = request.getPriority();
            Priority newPriority = getEscalatedPriority(oldPriority);

            if (oldPriority != newPriority) {
                escalated = escalatePriority(request, systemUser,
                        "SLA breached — auto-escalation applied");
            }
        }

        return escalated;
    }

    /**
     * Perform priority escalation and log it.
     */
    public boolean escalatePriority(ServiceRequest request, User performedBy, String reason) {
        Priority oldPriority = request.getPriority();
        Priority newPriority = getEscalatedPriority(oldPriority);

        if (oldPriority == newPriority) {
            return false; // Already at max priority
        }

        request.setPriority(newPriority);
        requestRepository.save(request);
        notificationService.notifyPriorityEscalation(request, oldPriority, newPriority);

        auditLogService.log(
                AuditAction.PRIORITY_ESCALATED,
                "ServiceRequest",
                request.getId(),
                oldPriority.name(),
                newPriority.name(),
                reason,
                performedBy
        );

        return true;
    }

    /**
     * Run escalation check on all active requests.
     * Returns the number of requests that were escalated.
     */
    public int runEscalationCheck(User systemUser) {
        int escalatedCount = 0;

        List<ServiceRequest> activeRequests = requestRepository.findByStatus(RequestStatus.OPEN);
        activeRequests.addAll(requestRepository.findByStatus(RequestStatus.IN_PROGRESS));
        activeRequests.addAll(requestRepository.findByStatus(RequestStatus.REOPENED));

        for (ServiceRequest request : activeRequests) {
            if (checkAndEscalate(request, systemUser)) {
                escalatedCount++;
            }
        }

        return escalatedCount;
    }

    /**
     * Check if a request needs manager attention (CRITICAL + BREACHED).
     */
    public boolean needsManagerAttention(ServiceRequest request) {
        return request.getPriority() == Priority.CRITICAL &&
               request.getSlaStatus() == SlaStatus.BREACHED;
    }

    /**
     * Get all requests that need manager attention.
     */
    public List<ServiceRequest> getRequestsNeedingManagerAttention() {
        List<ServiceRequest> active = requestRepository.findByStatus(RequestStatus.OPEN);
        active.addAll(requestRepository.findByStatus(RequestStatus.IN_PROGRESS));
        active.addAll(requestRepository.findByStatus(RequestStatus.REOPENED));

        return active.stream()
                .filter(this::needsManagerAttention)
                .toList();
    }
}
