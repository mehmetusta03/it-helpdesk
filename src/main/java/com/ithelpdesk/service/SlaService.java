package com.ithelpdesk.service;

import com.ithelpdesk.model.Priority;
import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.ServiceRequest;
import com.ithelpdesk.model.SlaStatus;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class SlaService {

    public LocalDateTime calculateDeadline(LocalDateTime createdAt, Priority priority) {
        if (createdAt == null || priority == null) {
            throw new IllegalArgumentException("createdAt and priority must not be null");
        }
        return createdAt.plus(priority.getSlaDuration());
    }

    public SlaStatus evaluateSlaStatus(ServiceRequest request, LocalDateTime now) {
        if (request.getPriority() == null || request.getSlaDeadline() == null) {
            return null;
        }

        // Already resolved or closed → MET or keep current
        if (request.getStatus() == RequestStatus.RESOLVED || request.getStatus() == RequestStatus.CLOSED) {
            if (request.getResolvedAt() != null && !request.getResolvedAt().isAfter(request.getSlaDeadline())) {
                return SlaStatus.MET;
            }
            if (request.getResolvedAt() != null && request.getResolvedAt().isAfter(request.getSlaDeadline())) {
                return SlaStatus.BREACHED;
            }
            return request.getSlaStatus();
        }

        Duration totalSla = request.getPriority().getSlaDuration();
        Duration elapsed = Duration.between(request.getCreatedAt(), now);
        double percentElapsed = (double) elapsed.toMinutes() / totalSla.toMinutes() * 100;

        if (percentElapsed >= 100) {
            return SlaStatus.BREACHED;
        } else if (percentElapsed >= 75) {
            return SlaStatus.AT_RISK;
        }
        return SlaStatus.ON_TRACK;
    }
}
