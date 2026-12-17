package com.fischer.heimdall.hub;

import java.util.Map;

/**
 * One instance side by side with the others.
 *
 * @param status       up, unauthorized (the token is wrong or missing), or down
 * @param heapPct      heap used, % of max
 * @param cpuPct       process CPU
 * @param worstP95Ms   the slowest endpoint's p95
 * @param errorRatePct 5xx over all calls of the last minute
 * @param firingAlerts alerts firing there
 */
public record InstanceSummary(
        String name, String url, String source, Map<String, String> labels,
        String status, String error, Long checkedAt,
        Double heapPct, Double cpuPct, Integer threads, String uptime, String version,
        Double requestsPerSecond, Double worstP95Ms, String worstEndpoint, Double errorRatePct,
        Integer firingAlerts) {}
