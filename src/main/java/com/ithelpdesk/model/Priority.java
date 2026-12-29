package com.ithelpdesk.model;

import java.time.Duration;

public enum Priority {
    CRITICAL(Duration.ofHours(4)),
    HIGH(Duration.ofHours(8)),
    MEDIUM(Duration.ofHours(24)),
    LOW(Duration.ofHours(72));

    private final Duration slaDuration;

    Priority(Duration slaDuration) {
        this.slaDuration = slaDuration;
    }

    public Duration getSlaDuration() {
        return slaDuration;
    }
}
