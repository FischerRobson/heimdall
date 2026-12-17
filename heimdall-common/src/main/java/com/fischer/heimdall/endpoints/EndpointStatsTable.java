package com.fischer.heimdall.endpoints;







import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class EndpointStatsTable {
    private final Map<String, EndpointStats> stats = new ConcurrentHashMap<>();

    public void record(String httpMethod, String route, long durationNanos, int status) {
        if (httpMethod == null || route == null) return;
        stats.computeIfAbsent(httpMethod + ' ' + route, k -> new EndpointStats())
                .record(durationNanos, status);
    }

    public List<EndpointStatsView> snapshot() {
        return stats.entrySet().stream()
                .map(e -> {
                    String key = e.getKey();
                    int space = key.indexOf(' ');
                    return e.getValue().snapshot(key.substring(0, space), key.substring(space + 1));
                })
                .sorted(Comparator.comparingLong(EndpointStatsView::getCalls).reversed()
                        .thenComparing(EndpointStatsView::getRoute))
                .toList();
    }

    public Map<String, long[]> histograms() {
        Map<String, long[]> result = new HashMap<>();
        stats.forEach((key, s) -> result.put(key, s.histogramCounts()));
        return result;
    }

    public void reset() {
        stats.clear();
    }
}
