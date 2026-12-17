package com.fischer.heimdall.beans;

import com.fischer.heimdall.stats.LatencyHistogram;
import com.fischer.heimdall.stats.RateWindow;

import java.util.concurrent.atomic.AtomicLong;

/**
 * Live counters for one monitored method. Updated on every call from many threads,
 * so everything is atomic or volatile — no locks on the hot path.
 */
public class MethodStats {

    private static final int MAX_ERROR_LENGTH = 300;

    private final AtomicLong calls = new AtomicLong();
    private final AtomicLong errors = new AtomicLong();
    private final AtomicLong totalNanos = new AtomicLong();
    private final AtomicLong minNanos = new AtomicLong(Long.MAX_VALUE);
    private final AtomicLong maxNanos = new AtomicLong();
    private final LatencyHistogram histogram = new LatencyHistogram();
    private final RateWindow window = new RateWindow();
    private volatile long lastCalledAt;   // epoch millis, 0 = never
    private volatile String lastError;

    public void record(long durationNanos, Throwable failure) {
        boolean error = failure != null && !isClientError(failure);
        calls.incrementAndGet();
        totalNanos.addAndGet(durationNanos);
        minNanos.accumulateAndGet(durationNanos, Math::min);
        maxNanos.accumulateAndGet(durationNanos, Math::max);
        histogram.record(durationNanos);
        window.record(error);
        lastCalledAt = System.currentTimeMillis();
        if (error) {
            errors.incrementAndGet();
            lastError = describe(failure);
        }
    }

    /**
     * A JAX-RS exception with a 4xx status (NotFoundException, BadRequestException...) is
     * the caller's mistake answered on purpose, not a failure of the method.
     */
    public static boolean isClientError(Throwable failure) {
        Integer status = statusOf(failure);
        return status != null && status >= 400 && status < 500;
    }

    /**
     * The HTTP status an exception answers with, without depending on a framework:
     * JAX-RS' WebApplicationException (getResponse().getStatus()) or Spring's
     * ResponseStatusException / ErrorResponse (getStatusCode().value()).
     */
    static Integer statusOf(Throwable failure) {
        if (failure == null) return null;
        try {
            Object response = call(failure, "getResponse");
            if (response != null) {
                Object status = call(response, "getStatus");
                if (status instanceof Integer i) return i;
            }
            Object code = call(failure, "getStatusCode");
            if (code != null) {
                Object value = call(code, "value");
                if (value instanceof Integer i) return i;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // not an exception that carries a status
        }
        return null;
    }

    private static Object call(Object target, String method) throws ReflectiveOperationException {
        java.lang.reflect.Method m;
        try {
            m = target.getClass().getMethod(method);
        } catch (NoSuchMethodException e) {
            return null;
        }
        if (m.getParameterCount() != 0) return null;
        return m.invoke(target);
    }

    /**
     * Point-in-time copy. The counters are read one by one, so under load the values
     * can be off by a call or two relative to each other — fine for a dashboard.
     */
    public MethodStatsView snapshot(String method, long slowThresholdMs) {
        return snapshot(method, slowThresholdMs, DEFAULT_ERROR_RATE_THRESHOLD);
    }

    public MethodStatsView snapshot(String method, long slowThresholdMs, double errorRateThresholdPct) {
        long n = calls.get();
        long err = errors.get();
        double avgMs = n == 0 ? 0 : toMs(totalNanos.get()) / n;
        long min = minNanos.get();
        LatencyHistogram.Percentiles p = histogram.percentiles();
        RateWindow.Rate recent = window.rate();
        return new MethodStatsView(
                method,
                n,
                err,
                round(avgMs),
                n == 0 || min == Long.MAX_VALUE ? 0 : round(toMs(min)),
                round(toMs(maxNanos.get())),
                p.p50Ms(),
                p.p95Ms(),
                p.p99Ms(),
                recent.perSecond(),
                recent.errorRatePct(),
                lastCalledAt,
                lastError,
                Health.of(recent.errorRatePct(), errorRateThresholdPct, avgMs, slowThresholdMs)
        );
    }

    /** Percentage (0–100) of the last minute's calls that may fail before a method shows as error. */
    public static final double DEFAULT_ERROR_RATE_THRESHOLD = 5.0;

    private static String describe(Throwable t) {
        String msg = t.getClass().getSimpleName() + (t.getMessage() != null ? ": " + t.getMessage() : "");
        return msg.length() > MAX_ERROR_LENGTH ? msg.substring(0, MAX_ERROR_LENGTH) + "..." : msg;
    }

    private static double toMs(long nanos) {
        return nanos / 1_000_000.0;
    }

    private static double round(double ms) {
        return Math.round(ms * 100) / 100.0;
    }

    /** Ordered from best to worst, so the worst of several can be picked with max(). */
    public enum Health {
        ok, slow, error;

        /**
         * Judged on the last minute: a method that failed an hour ago and has worked
         * since is healthy again, without anyone pressing "clear stats".
         */
        static Health of(double recentErrorRatePct, double errorRateThresholdPct, double avgMs, long slowThresholdMs) {
            if (recentErrorRatePct > errorRateThresholdPct) return error;
            if (avgMs > slowThresholdMs) return slow;
            return ok;
        }
    }
}
