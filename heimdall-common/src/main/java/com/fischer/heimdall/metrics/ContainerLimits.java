package com.fischer.heimdall.metrics;

public record ContainerLimits(String source, Double memoryLimitMb, Double memoryUsedMb, Double cpuLimit) {
    public static final ContainerLimits NONE = new ContainerLimits(null, null, null, null);
}
