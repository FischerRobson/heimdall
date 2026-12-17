package com.fischer.heimdall.endpoints;

public record EndpointStatsView(
        String httpMethod,
        String route,
        long calls,
        long clientErrors,
        long serverErrors,
        double avgMs,
        double p50Ms,
        double p95Ms,
        double p99Ms,
        double maxMs,
        double requestsPerSecond,
        double errorRatePct,
        long lastCalledAt
) {}
