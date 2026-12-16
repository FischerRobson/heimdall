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
    CAPTURE_HEADERS("capture-headers", true);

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
