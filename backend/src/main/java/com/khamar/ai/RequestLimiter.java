package com.khamar.ai;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Sliding one-minute window plus a per-calendar-day counter (in the clock's zone). Free AI models have small
 * quotas, so requests over the limit are refused locally without touching the network.
 */
public final class RequestLimiter {

    private static final Duration WINDOW = Duration.ofMinutes(1);

    private final int maxPerMinute;
    private final int maxPerDay;
    private final Clock clock;
    private final Deque<Instant> recent = new ArrayDeque<>();
    private LocalDate currentDay;
    private int usedToday;

    public RequestLimiter(int maxPerMinute, int maxPerDay, Clock clock) {
        if (maxPerMinute < 0 || maxPerDay < 0) {
            throw new IllegalArgumentException("limits must not be negative");
        }
        this.maxPerMinute = maxPerMinute;
        this.maxPerDay = maxPerDay;
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /** @return {@code true} and records the request if both limits allow it; otherwise {@code false}. */
    public synchronized boolean tryAcquire() {
        Instant now = clock.instant();
        LocalDate today = LocalDate.ofInstant(now, clock.getZone());
        if (!today.equals(currentDay)) {
            currentDay = today;
            usedToday = 0;
        }
        Instant windowStart = now.minus(WINDOW);
        while (!recent.isEmpty() && !recent.peekFirst().isAfter(windowStart)) {
            recent.pollFirst();
        }
        if (recent.size() >= maxPerMinute || usedToday >= maxPerDay) {
            return false;
        }
        recent.addLast(now);
        usedToday++;
        return true;
    }
}
