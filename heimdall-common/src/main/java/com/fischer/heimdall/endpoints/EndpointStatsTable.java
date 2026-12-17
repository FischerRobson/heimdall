package com.fischer.heimdall.endpoints;


import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Request stats per endpoint of the host application: every request Heimdall traces is
 * counted here when its response ends. Unlike the trace registry, which keeps the last
 * requests only, nothing here is dropped until a reset.
 */
/** Calls per "METHOD route". heimdall-core's EndpointStatsRegistry is this as a bean. */
public class EndpointStatsTable {

    // a route template never contains a space, so "GET /orders/{id}" is unambiguous
    private final Map<String, EndpointStats> stats = new ConcurrentHashMap<>();

    public void record(String httpMethod, String route, long durationNanos, int status) {
        if (httpMethod == null || route == null) return;
        stats.computeIfAbsent(httpMethod + ' ' + route, k -> new EndpointStats())
                .record(durationNanos, status);
    }

    /** Busiest endpoints first. */
    public List<EndpointStatsView> snapshot() {
        return stats.entrySet().stream()
                .map(e -> {
                    String key = e.getKey();
                    int space = key.indexOf(' ');
                    return e.getValue().snapshot(key.substring(0, space), key.substring(space + 1));
                })
                .sorted(Comparator.comparingLong(EndpointStatsView::calls).reversed()
                        .thenComparing(EndpointStatsView::route))
                .toList();
    }

    /** Latency bucket counts per "METHOD route", for percentiles over an interval. */
    public java.util.Map<String, long[]> histograms() {
        java.util.Map<String, long[]> result = new java.util.HashMap<>();
        stats.forEach((key, s) -> result.put(key, s.histogramCounts()));
        return result;
    }

    public void reset() {
        stats.clear();
    }
}
