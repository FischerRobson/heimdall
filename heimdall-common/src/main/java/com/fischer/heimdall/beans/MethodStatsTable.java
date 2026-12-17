package com.fischer.heimdall.beans;







import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class MethodStatsTable {
    private final Map<String, Map<String, MethodStats>> stats = new ConcurrentHashMap<>();

    protected long slowThresholdMs = 500;

    public void configure(long slowThresholdMs, double errorRateThresholdPct) {
        this.slowThresholdMs = slowThresholdMs;
        this.errorRateThresholdPct = errorRateThresholdPct;
    }

    public void record(String className, String methodName, long durationNanos, Throwable failure) {
        stats.computeIfAbsent(className, k -> new ConcurrentHashMap<>())
                .computeIfAbsent(methodName, k -> new MethodStats())
                .record(durationNanos, failure);
    }

    protected double errorRateThresholdPct = MethodStats.DEFAULT_ERROR_RATE_THRESHOLD;

    public long getSlowThresholdMs() {
        return slowThresholdMs;
    }

    public List<BeanStatsView> snapshot() {
        return stats.entrySet().stream()
                .map(e -> toView(e.getKey(), e.getValue()))
                .sorted(Comparator.comparing(BeanStatsView::getHealth).reversed()
                        .thenComparing(Comparator.comparingLong(BeanStatsView::getCalls).reversed()))
                .toList();
    }

    public void reset() {
        stats.clear();
    }

    private BeanStatsView toView(String className, Map<String, MethodStats> methods) {
        List<MethodStatsView> rows = methods.entrySet().stream()
                .map(e -> e.getValue().snapshot(e.getKey(), slowThresholdMs, errorRateThresholdPct))
                .sorted(Comparator.comparing(MethodStatsView::getHealth).reversed()
                        .thenComparing(Comparator.comparingLong(MethodStatsView::getCalls).reversed()))
                .toList();

        long calls = rows.stream().mapToLong(MethodStatsView::getCalls).sum();
        long errors = rows.stream().mapToLong(MethodStatsView::getErrors).sum();

        double avgMs = calls == 0 ? 0
                : Math.round(rows.stream().mapToDouble(r -> r.getAvgMs() * r.getCalls()).sum() / calls * 100) / 100.0;
        double maxMs = rows.stream().mapToDouble(MethodStatsView::getMaxMs).max().orElse(0);
        MethodStats.Health health = rows.stream().map(MethodStatsView::getHealth)
                .max(Comparator.naturalOrder()).orElse(MethodStats.Health.ok);

        String simpleName = className.substring(className.lastIndexOf('.') + 1);
        return new BeanStatsView(className, simpleName, calls, errors, avgMs, maxMs, health, rows);
    }
}
