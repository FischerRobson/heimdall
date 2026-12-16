package com.fischer.heimdall.config;

/**
 * Parts of Heimdall that can be turned on or off one by one with
 * {@code heimdall.features.<key>=true|false}.
 *
 * Sensitive features expose data or affect the running JVM (a heap dump pauses it and
 * holds every secret in memory; captured bodies and headers can carry personal data).
 * When not configured they are on in dev and test, and off in prod.
 */
public enum Feature {

    /** Download a heap dump from the dashboard. */
    HEAP_DUMP("heap-dump", true),
    /** Keep request and response bodies in traces (secrets are masked either way). */
    CAPTURE_BODIES("capture-bodies", true),
    /** Keep request/response headers and cookie names in traces. */
    CAPTURE_HEADERS("capture-headers", true),
    /** Live application log on the runtime page. */
    LOGS("logs", true),
    /** Change logger levels at runtime. */
    LOG_LEVELS("log-levels", true),
    /** Show the effective configuration (secrets masked) and the installed extensions. */
    CONFIG("config", true),
    /** Pause and resume @Scheduled jobs. */
    SCHEDULER_CONTROL("scheduler-control", true),
    /** Invalidate application caches (heimdall-cache module). */
    CACHE_CONTROL("cache-control", true),
    /** JFR recordings, CPU sampling (flame graph) and virtual thread pinning. */
    JFR("jfr", true),
    /** Live class histogram: walks the whole heap at a safepoint, pausing the JVM briefly. */
    HEAP_HISTOGRAM("heap-histogram", true);

    private final String key;
    private final boolean sensitive;

    Feature(String key, boolean sensitive) {
        this.key = key;
        this.sensitive = sensitive;
    }

    /** The name used in configuration and in {@code /heimdall/api/features}. */
    public String key() {
        return key;
    }

    public boolean sensitive() {
        return sensitive;
    }
}
