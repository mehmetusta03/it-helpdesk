package com.ithelpdesk.support;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

/** Test clock that only moves when a test moves it, so deadline boundaries can be hit exactly. */
public class MutableClock extends Clock {

    private Instant now = Instant.EPOCH;

    public void set(LocalDateTime time) {
        now = time.toInstant(ZoneOffset.UTC);
    }

    public void advance(Duration duration) {
        now = now.plus(duration);
    }

    @Override public Instant instant() { return now; }
    @Override public ZoneId getZone() { return ZoneOffset.UTC; }
    @Override public Clock withZone(ZoneId zone) { return Clock.fixed(now, zone); }
}
