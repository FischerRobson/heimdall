package com.fischer.heimdall.history;

import com.fischer.heimdall.metrics.GarbageCollector;
import com.fischer.heimdall.metrics.Metrics;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToDoubleFunction;

/**
 * Folds snapshots into one {@link AggregatedSnapshot} per minute and keeps the last
 * {@code limit} minutes. Fed by MetricsHistory on every collection; not thread-safe on
 * its own (MetricsHistory synchronizes).
 */
class MinuteAggregator {

    // series that are a level at the moment of each snapshot: averaged and maxed
    private static final Map<String, ToDoubleFunction<Metrics>> LEVELS = new LinkedHashMap<>();

    static {
        LEVELS.put("memory", m -> m.getMemoryInfo() == null ? Double.NaN : m.getMemoryInfo().getInUsage());
        LEVELS.put("nonheap", m -> m.getMemoryPools() == null ? Double.NaN
                : m.getMemoryPools().nonHeapUsedMb() + m.getMemoryPools().directUsedMb());
        LEVELS.put("cpu", m -> m.getCpuInfo() == null ? Double.NaN : m.getCpuInfo().getSystemCpuLoad());
        LEVELS.put("processCpu", m -> m.getCpuInfo() == null ? Double.NaN : m.getCpuInfo().getProcessCpuLoad());
        LEVELS.put("threads", m -> m.getThreadInfo() == null ? Double.NaN : m.getThreadInfo().getThreadCount());
        LEVELS.put("alloc", m -> m.getGcActivity() == null || m.getGcActivity().allocationRateMbPerSec() == null
                ? Double.NaN : m.getGcActivity().allocationRateMbPerSec());
        LEVELS.put("pause", m -> m.getGcActivity() == null ? Double.NaN : m.getGcActivity().maxDurationMsLastMinute());
    }

    private final Deque<AggregatedSnapshot> closed = new ArrayDeque<>();
    private int limit;

    private Instant currentMinute;
    private Window current;
    // cumulative GC time of the previous snapshot, to turn the counter into time per minute
    private double previousGcTotal = Double.NaN;

    MinuteAggregator(int limit) {
        this.limit = Math.max(limit, 1);
    }

    void setLimit(int limit) {
        this.limit = Math.max(limit, 1);
    }

    void add(MetricsSnapshot snapshot) {
        Instant minute = snapshot.getTimestamp().truncatedTo(ChronoUnit.MINUTES);
        if (currentMinute == null || !minute.equals(currentMinute)) {
            if (current != null) {
                closed.addLast(current.toSnapshot(currentMinute));
                while (closed.size() > limit) closed.removeFirst();
            }
            currentMinute = minute;
            current = new Window();
        }
        current.add(snapshot.getMetrics(), gcDelta(snapshot.getMetrics()));
    }

    /** Oldest first; the last entry is the minute still in progress. */
    List<AggregatedSnapshot> getAll() {
        List<AggregatedSnapshot> all = new ArrayList<>(closed);
        if (current != null) {
            all.add(current.toSnapshot(currentMinute));
            // the minute in progress counts towards the limit too
            while (all.size() > limit) all.removeFirst();
        }
        return all;
    }

    private double gcDelta(Metrics metrics) {
        if (metrics.getGarbageCollectorInfo() == null || metrics.getGarbageCollectorInfo().getGarbageCollectorList() == null) {
            return Double.NaN;
        }
        double total = metrics.getGarbageCollectorInfo().getGarbageCollectorList().stream()
                .mapToDouble(GarbageCollector::getCollectionTime).sum();
        double delta = Double.isNaN(previousGcTotal) ? 0 : Math.max(0, total - previousGcTotal);
        previousGcTotal = total;
        return delta;
    }

    private static final class Window {
        private int samples;
        private final Map<String, double[]> sums = new LinkedHashMap<>();   // key -> {sum, max, count}
        private double gcTime;
        private boolean gcSeen;

        void add(Metrics metrics, double gcDelta) {
            samples++;
            LEVELS.forEach((key, extractor) -> {
                double value = extractor.applyAsDouble(metrics);
                if (Double.isNaN(value)) return;
                double[] acc = sums.computeIfAbsent(key, k -> new double[]{0, Double.NEGATIVE_INFINITY, 0});
                acc[0] += value;
                acc[1] = Math.max(acc[1], value);
                acc[2]++;
            });
            if (!Double.isNaN(gcDelta)) {
                gcTime += gcDelta;
                gcSeen = true;
            }
        }

        AggregatedSnapshot toSnapshot(Instant minute) {
            Map<String, AggregatedSnapshot.Stat> series = new LinkedHashMap<>();
            sums.forEach((key, acc) -> series.put(key, new AggregatedSnapshot.Stat(round(acc[0] / acc[2]), round(acc[1]))));
            if (gcSeen) series.put("gc", new AggregatedSnapshot.Stat(round(gcTime), round(gcTime)));
            return new AggregatedSnapshot(minute, samples, series);
        }

        private static double round(double value) {
            return Math.round(value * 10.0) / 10.0;
        }
    }
}
