package com.ithelpdesk.service;

import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.ServiceRequest;
import com.ithelpdesk.model.User;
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

    /**
     * Work on a request belongs to its assigned technician, the decision on the result to its requester.
     * A manager may do both.
     */
    public boolean mayMoveTo(ServiceRequest request, RequestStatus target, User actor) {
        if (actor == null) {
            return false;
        }
        if (actor.getRole() == Role.MANAGER) {
            return true;
        }
        return TECHNICIAN_ALLOWED_TARGETS.contains(target)
                ? isAssignedTechnician(request, actor)
                : isSameUser(request.getRequester(), actor);
    }

    public void validateActor(ServiceRequest request, RequestStatus target, User actor) {
        if (!mayMoveTo(request, target, actor)) {
            throw new UnauthorizedActionException(TECHNICIAN_ALLOWED_TARGETS.contains(target)
                    ? "Bu işlemi yalnızca atanan teknisyen veya yönetici yapabilir."
                    : "Bu işlemi yalnızca talebi açan kişi veya yönetici yapabilir.");
        }
    }

    /** After this many reopenings only a manager may reopen the request again. */
    public static final int REOPEN_LIMIT = 3;

    public boolean needsManagerToReopen(ServiceRequest request, User actor) {
        return request.getReopenCount() >= REOPEN_LIMIT && (actor == null || actor.getRole() != Role.MANAGER);
    }

    /** The resolution note is written by the assigned technician or a manager. */
    public boolean mayWriteResolution(ServiceRequest request, User actor) {
        return actor != null && (actor.getRole() == Role.MANAGER || isAssignedTechnician(request, actor));
    }

    /** Technicians share one queue, so they see every request. Employees see only their own. */
    public boolean mayView(ServiceRequest request, User viewer) {
        return viewer != null
                && (viewer.getRole() != Role.EMPLOYEE || isSameUser(request.getRequester(), viewer));
    }

    private boolean isAssignedTechnician(ServiceRequest request, User user) {
        return user.getRole() == Role.TECHNICIAN && isSameUser(request.getAssignedTechnician(), user);
    }

    private boolean isSameUser(User expected, User actual) {
        return expected != null && expected.getId() != null && expected.getId().equals(actual.getId());
    }

    public void validateAssignment(Role userRole) {
        if (userRole != Role.MANAGER) {
            throw new UnauthorizedActionException(
                    "Only MANAGER role can assign or reassign technicians"
            );
        }
    }
}
