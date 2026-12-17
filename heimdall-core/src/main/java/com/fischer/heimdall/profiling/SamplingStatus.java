package com.fischer.heimdall.profiling;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class SamplingStatus {
    private final boolean available;
    private final boolean sampling;
    private final long startedAt;
    private final long samples;
    private final int pinnedEvents;
}
