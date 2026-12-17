package com.fischer.heimdall.beans;

/**
 * JSON shape of one method's stats. Times are in milliseconds. Calls, errors and times
 * are since startup (or the last reset); callsPerSecond and recentErrorRatePct cover the
 * last minute, and health is judged on them.
 */
public record MethodStatsView(
        String method,
        long calls,
        long errors,
        double avgMs,
        double minMs,
        double maxMs,
        double p50Ms,
        double p95Ms,
        double p99Ms,
        // last minute
        double callsPerSecond,
        double recentErrorRatePct,
        long lastCalledAt,
        String lastError,
        MethodStats.Health health
) {}
