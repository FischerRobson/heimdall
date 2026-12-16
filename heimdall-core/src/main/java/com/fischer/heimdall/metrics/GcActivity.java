package com.fischer.heimdall.metrics;

/**
 * Garbage collection over the last minute, from the GC events, plus the allocation
 * rate since the previous snapshot. {@code allocationRateMbPerSec} is null when unknown.
 */
public record GcActivity(
        int collectionsLastMinute,
        long maxDurationMsLastMinute,
        long totalDurationMsLastMinute,
        Double allocationRateMbPerSec
) {}
