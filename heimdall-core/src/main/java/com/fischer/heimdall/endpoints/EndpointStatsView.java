package com.fischer.heimdall.endpoints;

/**
 * JSON shape of one endpoint's stats. Times in milliseconds. Counts and times since
 * startup (or the last reset); requestsPerSecond and errorRatePct (5xx, 0–100) over the
 * last minute. 4xx answers count as clientErrors, never as errors.
 */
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
