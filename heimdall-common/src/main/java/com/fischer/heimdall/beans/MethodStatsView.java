package com.fischer.heimdall.beans;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class MethodStatsView {
    private final String method;
    private final long calls;
    private final long errors;
    private final double avgMs;
    private final double minMs;
    private final double maxMs;
    private final double p50Ms;
    private final double p95Ms;
    private final double p99Ms;
    private final double callsPerSecond;
    private final double recentErrorRatePct;
    private final long lastCalledAt;
    private final String lastError;
    private final MethodStats.Health health;
}
