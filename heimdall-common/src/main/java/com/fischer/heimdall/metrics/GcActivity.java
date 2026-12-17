package com.fischer.heimdall.metrics;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class GcActivity {
    private final int collectionsLastMinute;
    private final long maxDurationMsLastMinute;
    private final long totalDurationMsLastMinute;
    private final Double allocationRateMbPerSec;
}
