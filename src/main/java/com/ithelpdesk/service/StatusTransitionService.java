package com.ithelpdesk.service;

import com.ithelpdesk.model.RequestStatus;
import com.ithelpdesk.model.Role;
import com.ithelpdesk.model.ServiceRequest;
import com.ithelpdesk.model.User;
import com.ithelpdesk.exception.InvalidTransitionException;
import com.ithelpdesk.exception.UnauthorizedActionException;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class StatusTransitionService {

    /** After this many reopenings the problem needs a new request. */
    public static final int MAX_REOPENINGS = 3;

    private static final Set<RequestStatus> TECHNICIAN_ALLOWED_TARGETS = Set.of(
            RequestStatus.IN_PROGRESS, RequestStatus.RESOLVED
    );

    private static final String WORKER_ONLY =
            "Bu işlemi yalnızca talebe atanmış teknisyen veya yönetici yapabilir.";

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
     * Role checks alone are not enough: work belongs to the assigned technician and
     * confirming (CLOSED) or rejecting (REOPENED) a solution belongs to the requester.
     * A MANAGER may do both.
     */
    public void validateActor(ServiceRequest request, RequestStatus target, User actor) {
        if (!isAuthorized(request, target, actor)) {
            throw new UnauthorizedActionException(TECHNICIAN_ALLOWED_TARGETS.contains(target)
                    ? WORKER_ONLY
                    : "Çözülen talebi yalnızca talep sahibi veya yönetici kapatabilir ya da yeniden açabilir.");
        }
    }

    /** Conditions on the request itself, which apply to every role. */
    public void validateConditions(ServiceRequest request, RequestStatus target) {
        if (target == RequestStatus.RESOLVED && isBlank(request.getResolutionNotes())) {
            throw new InvalidTransitionException("Resolution notes are required before resolving a request");
        }
        if (target == RequestStatus.REOPENED && isReopenLimitReached(request)) {
            throw new InvalidTransitionException("Request has already been reopened " + MAX_REOPENINGS
                    + " times. Maximum reopen limit reached. Please create a new request.");
        }
    }

    public boolean isReopenLimitReached(ServiceRequest request) {
        return request.getReopenCount() >= MAX_REOPENINGS;
    }

    private boolean isBlank(String text) {
        return text == null || text.isBlank();
    }

    private boolean isAuthorized(ServiceRequest request, RequestStatus target, User actor) {
        return TECHNICIAN_ALLOWED_TARGETS.contains(target)
                ? canWorkOn(request, actor)
                : actor.getRole() == Role.MANAGER || isSameUser(request.getRequester(), actor);
    }

    /** Only the assigned technician or a MANAGER may work on a request. */
    public boolean canWorkOn(ServiceRequest request, User actor) {
        return actor.getRole() == Role.MANAGER || (actor.getRole() == Role.TECHNICIAN
                && isSameUser(request.getAssignedTechnician(), actor));
    }

    /** Statuses this user may move the request to; the detail page offers only these. */
    public List<RequestStatus> allowedTargets(ServiceRequest request, User actor) {
        return Arrays.stream(RequestStatus.values())
                .filter(request.getStatus()::canTransitionTo)
                .filter(target -> isAuthorized(request, target, actor))
                .filter(target -> target != RequestStatus.REOPENED || !isReopenLimitReached(request))
                .toList();
    }

    public void validateWorker(ServiceRequest request, User actor) {
        if (!canWorkOn(request, actor)) {
            throw new UnauthorizedActionException(WORKER_ONLY);
        }
    }

    private boolean isSameUser(User expected, User actor) {
        return expected != null && expected.getId().equals(actor.getId());
    }

    public void validateAssignment(Role userRole) {
        if (userRole != Role.MANAGER) {
            throw new UnauthorizedActionException(
                    "Only MANAGER role can assign or reassign technicians"
            );
        }
    }
}
