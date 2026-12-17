package com.fischer.heimdall.metrics;

import com.fasterxml.jackson.annotation.JsonProperty;

public record GcEvent(
        long timestamp,
        String collector,
        String action,
        String cause,
        long durationMs,
        double heapBeforeMb,
        double heapAfterMb
) {
    @JsonProperty("freedMb")
    public double freedMb() {
        return Math.round((heapBeforeMb - heapAfterMb) * 10.0) / 10.0;
    }
}
