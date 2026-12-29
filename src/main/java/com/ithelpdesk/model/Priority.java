package com.ithelpdesk.model;

import java.time.Duration;

public enum Priority {
    CRITICAL(Duration.ofHours(4), Duration.ofMinutes(30)),
    HIGH(Duration.ofHours(8), Duration.ofHours(1)),
    MEDIUM(Duration.ofHours(24), Duration.ofHours(4)),
    LOW(Duration.ofHours(72), Duration.ofHours(8));

    private final Duration slaDuration;
    private final Duration responseDuration;

    Priority(Duration slaDuration, Duration responseDuration) {
        this.slaDuration = slaDuration;
        this.responseDuration = responseDuration;
    }

    public Duration getSlaDuration() {
        return slaDuration;
    }

    /** Time allowed until support staff first respond; {@link #getSlaDuration()} is the time to resolve. */
    public Duration getResponseDuration() {
        return responseDuration;
    }
}
