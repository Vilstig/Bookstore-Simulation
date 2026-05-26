package pl.edu.pwr.ztw.books.ratelimit;

import java.time.Duration;

public enum Policy {
    /** Anonymous, per-IP — for unauthenticated endpoints that touch external services. */
    AUTH(10, Duration.ofMinutes(1)),
    /** Per-user — for the high-frequency POST /events tracking endpoint. */
    EVENTS_POST(60, Duration.ofMinutes(1)),
    /** Per-user — default for read endpoints (GET). */
    READS(120, Duration.ofMinutes(1)),
    /** Per-user — default for non-GET endpoints (POST/PUT/PATCH/DELETE). */
    WRITES(30, Duration.ofMinutes(1)),
    /** Anonymous, per-IP — generous bucket for /actuator probes so health
     *  checkers (LBs, k8s, monitoring) never trip while still stopping spam. */
    HEALTH(600, Duration.ofMinutes(1));

    private final long capacity;
    private final Duration period;

    Policy(long capacity, Duration period) {
        this.capacity = capacity;
        this.period = period;
    }

    public long capacity() {
        return capacity;
    }

    public Duration period() {
        return period;
    }
}
