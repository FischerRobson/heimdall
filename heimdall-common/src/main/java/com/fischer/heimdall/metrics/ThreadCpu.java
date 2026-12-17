package com.fischer.heimdall.metrics;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class ThreadCpu {
    private final long id;
    private final String name;
    private final String state;
    private final double cpuPercent;
}
