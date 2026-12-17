package com.fischer.heimdall.endpoints;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class EndpointStatsView {
    private final String httpMethod;
    private final String route;
    private final long calls;
    private final long clientErrors;
    private final long serverErrors;
    private final double avgMs;
    private final double p50Ms;
    private final double p95Ms;
    private final double p99Ms;
    private final double maxMs;
    private final double requestsPerSecond;
    private final double errorRatePct;
    private final long lastCalledAt;
}
