package com.fischer.heimdall.history;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;
import java.util.Map;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class AggregatedSnapshot {
    private final Instant timestamp;
    private final int samples;
    private final Map<String, Stat> series;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class Stat {
        private final double avg;
        private final double max;
    }
}
