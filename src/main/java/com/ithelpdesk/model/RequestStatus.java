package com.ithelpdesk.model;

import java.util.Map;
import java.util.Set;

public enum RequestStatus {
    OPEN,
    IN_PROGRESS,
    RESOLVED,
    CLOSED,
    REOPENED;

    private static final Map<RequestStatus, Set<RequestStatus>> VALID_TRANSITIONS = Map.of(
            OPEN, Set.of(IN_PROGRESS),
            IN_PROGRESS, Set.of(RESOLVED),
            RESOLVED, Set.of(CLOSED, REOPENED),
            REOPENED, Set.of(IN_PROGRESS),
            CLOSED, Set.of()
    );

    public boolean canTransitionTo(RequestStatus target) {
        return VALID_TRANSITIONS.getOrDefault(this, Set.of()).contains(target);
    }
}
