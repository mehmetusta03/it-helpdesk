package com.ithelpdesk.service;

import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.exception.InvalidTransitionException;
import com.ithelpdesk.exception.UnauthorizedActionException;
import org.springframework.stereotype.Service;

import java.util.Set;

@Service
public class StatusTransitionService {

    private static final Set<RequestStatus> TECHNICIAN_ALLOWED_TARGETS = Set.of(
            RequestStatus.IN_PROGRESS, RequestStatus.RESOLVED
    );

    public void validateTransition(RequestStatus current, RequestStatus target, Role userRole) {
        if (!current.canTransitionTo(target)) {
            throw new InvalidTransitionException(
                    "Invalid status transition: " + current + " → " + target
            );
        }

        if (TECHNICIAN_ALLOWED_TARGETS.contains(target) && userRole == Role.EMPLOYEE) {
            throw new UnauthorizedActionException(
                    "Role " + userRole + " is not authorized to set status to " + target
            );
        }
    }

    public void validateAssignment(Role userRole) {
        if (userRole != Role.MANAGER) {
            throw new UnauthorizedActionException(
                    "Only MANAGER role can assign or reassign technicians"
            );
        }
    }
}
