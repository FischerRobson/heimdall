package com.fischer.heimdall.metrics;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class ContainerLimits {
    private final String source;
    private final Double memoryLimitMb;
    private final Double memoryUsedMb;
    private final Double cpuLimit;

    public static final ContainerLimits NONE = new ContainerLimits(null, null, null, null);
}
