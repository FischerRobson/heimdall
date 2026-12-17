package com.fischer.heimdall.history;







import java.time.Instant;
import java.util.Map;

public record AggregatedSnapshot(Instant timestamp, int samples, Map<String, Stat> series) {
    public record Stat(double avg, double max) {}
}
