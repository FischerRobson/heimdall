package com.fischer.heimdall.beans;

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

        double callsPerSecond,
        double recentErrorRatePct,
        long lastCalledAt,
        String lastError,
        MethodStats.Health health
) {}
