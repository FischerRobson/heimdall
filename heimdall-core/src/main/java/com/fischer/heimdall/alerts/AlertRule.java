package com.fischer.heimdall.alerts;

/**
 * What an alert watches. A rule fires when its value stays above the threshold for the
 * rule's duration, and resolves once it falls to 90% of the threshold (so a value
 * hovering around the line doesn't flap).
 */
public enum AlertRule {
    HEAP("heap", "heap used", "%", 90, "1m"),
    CPU("cpu", "process CPU", "%", 90, "2m"),
    BLOCKED_THREADS("blocked-threads", "blocked threads", "", 10, "1m"),
    DEADLOCK("deadlock", "deadlocked threads", "", 0, "0s"),
    POOL("pool", "connection pool usage", "%", 90, "1m"),
    KAFKA_LAG("kafka-lag", "Kafka consumer lag", " records", 1000, "2m"),
    ENDPOINT_P95("endpoint-p95", "p95 over the last minute", " ms", 1000, "2m"),
    ENDPOINT_ERRORS("endpoint-errors", "5xx rate over the last minute", "%", 5, "1m"),
    GC_TIME("gc-time", "time in GC over the last minute", "%", 10, "1m"),
    // with heimdall-health: 1 while a check is DOWN
    HEALTH_DOWN("health-down", "health check DOWN", "", 0, "0s");

    private final String key;
    private final String description;
    private final String unit;
    private final double defaultThreshold;
    private final String defaultFor;

    AlertRule(String key, String description, String unit, double defaultThreshold, String defaultFor) {
        this.key = key;
        this.description = description;
        this.unit = unit;
        this.defaultThreshold = defaultThreshold;
        this.defaultFor = defaultFor;
    }

    /** As in heimdall.alert.&lt;key&gt;.threshold */
    public String key() { return key; }
    public String description() { return description; }
    public String unit() { return unit; }
    public double defaultThreshold() { return defaultThreshold; }
    public String defaultFor() { return defaultFor; }
}
