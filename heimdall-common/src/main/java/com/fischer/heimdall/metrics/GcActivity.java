package com.fischer.heimdall.metrics;

public record GcActivity(
        int collectionsLastMinute,
        long maxDurationMsLastMinute,
        long totalDurationMsLastMinute,
        Double allocationRateMbPerSec
) {}
