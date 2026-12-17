package com.fischer.heimdall.config;

public enum Feature {
    HEAP_DUMP("heap-dump", true, true),

    CAPTURE_BODIES("capture-bodies", true, false),

    CAPTURE_HEADERS("capture-headers", true, false),

    LOGS("logs", true, false),

    LOG_LEVELS("log-levels", true, true),

    CONFIG("config", true, false),

    SCHEDULER_CONTROL("scheduler-control", true, true),

    CACHE_CONTROL("cache-control", true, true),

    JFR("jfr", true, true),

    HEAP_HISTOGRAM("heap-histogram", true, true);

    private final String key;
    private final boolean sensitive;
    private final boolean action;

    Feature(String key, boolean sensitive, boolean action) {
        this.key = key;
        this.sensitive = sensitive;
        this.action = action;
    }

    public String key() {
        return key;
    }

    public boolean sensitive() {
        return sensitive;
    }

    public boolean action() {
        return action;
    }
}
