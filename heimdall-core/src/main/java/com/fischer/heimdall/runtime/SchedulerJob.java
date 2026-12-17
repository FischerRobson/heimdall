package com.fischer.heimdall.runtime;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class SchedulerJob {
    private final String id;
    private final String method;
    private final Instant previousFireTime;
    private final Instant nextFireTime;
    private final boolean overdue;
    private final boolean paused;
}
