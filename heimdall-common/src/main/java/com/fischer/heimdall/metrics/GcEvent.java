package com.fischer.heimdall.metrics;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class GcEvent {
    private final long timestamp;
    private final String collector;
    private final String action;
    private final String cause;
    private final long durationMs;
    private final double heapBeforeMb;
    private final double heapAfterMb;

    @JsonProperty("freedMb")
    public double freedMb() {
        return Math.round((heapBeforeMb - heapAfterMb) * 10.0) / 10.0;
    }
}
