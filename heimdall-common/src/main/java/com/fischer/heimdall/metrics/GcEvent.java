package com.fischer.heimdall.metrics;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * One garbage collection, as the JVM reported it. For concurrent collectors (ZGC,
 * Shenandoah, G1's concurrent cycle) the duration is the cycle, not a stop-the-world
 * pause; {@code action} tells them apart ("end of minor GC", "end of GC cycle"...).
 */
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
