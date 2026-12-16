package com.fischer.heimdall.stats;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicLongArray;
import java.util.function.LongSupplier;

/**
 * Calls and errors over the last 60 seconds, in one slot per second, for "requests per
 * second" and "error rate right now" instead of since startup.
 *
 * A slot is reused when its second comes round again; the first writer of the new
 * second resets it. Under contention a call at the exact turn of a second can land in
 * the old count: fine for a dashboard, and no locks on the request path.
 */
public class RateWindow {

    static final int SECONDS = 60;

    private final AtomicLongArray second = new AtomicLongArray(SECONDS);
    private final AtomicLongArray calls = new AtomicLongArray(SECONDS);
    private final AtomicLongArray errors = new AtomicLongArray(SECONDS);
    private final AtomicLong firstSecond = new AtomicLong(-1);
    private final LongSupplier clockSeconds;

    public RateWindow() {
        this(() -> System.currentTimeMillis() / 1000);
    }

    // for tests
    public RateWindow(LongSupplier clockSeconds) {
        this.clockSeconds = clockSeconds;
    }

    public void record(boolean error) {
        long now = clockSeconds.getAsLong();
        firstSecond.compareAndSet(-1, now);
        int slot = (int) (now % SECONDS);
        long stamp = second.get(slot);
        if (stamp != now && second.compareAndSet(slot, stamp, now)) {
            calls.set(slot, 0);
            errors.set(slot, 0);
        }
        calls.incrementAndGet(slot);
        if (error) errors.incrementAndGet(slot);
    }

    public Rate rate() {
        long now = clockSeconds.getAsLong();
        long callCount = 0;
        long errorCount = 0;
        for (int slot = 0; slot < SECONDS; slot++) {
            long stamp = second.get(slot);
            if (stamp > now - SECONDS && stamp <= now) {
                callCount += calls.get(slot);
                errorCount += errors.get(slot);
            }
        }
        // a fresh endpoint hasn't been up for a full minute yet: divide by what it has
        long first = firstSecond.get();
        long span = first < 0 ? SECONDS : Math.max(1, Math.min(SECONDS, now - first + 1));
        double perSecond = Math.round((double) callCount / span * 100) / 100.0;
        double errorRate = callCount == 0 ? 0 : Math.round((double) errorCount / callCount * 1000) / 10.0;
        return new Rate(callCount, errorCount, perSecond, errorRate);
    }

    /** {@code errorRatePct} is 0–100. */
    public record Rate(long calls, long errors, double perSecond, double errorRatePct) {}
}
