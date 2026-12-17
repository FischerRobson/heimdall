package com.fischer.heimdall.hub;







import java.util.Map;

public record InstanceSummary(
        String name, String url, String source, Map<String, String> labels,
        String status, String error, Long checkedAt,
        Double heapPct, Double cpuPct, Integer threads, String uptime, String version,
        Double requestsPerSecond, Double worstP95Ms, String worstEndpoint, Double errorRatePct,
        Integer firingAlerts) {}
