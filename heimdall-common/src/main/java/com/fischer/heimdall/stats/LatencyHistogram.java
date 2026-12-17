package com.fischer.heimdall.stats;







import java.util.concurrent.atomic.AtomicLongArray;

public class LatencyHistogram {
    static final double FIRST_BOUND_NANOS = 100_000;
    static final double RATIO = 1.15;
    static final int BOUNDED_BUCKETS = 97;

    private static final double LOG_RATIO = Math.log(RATIO);

    private final AtomicLongArray counts = new AtomicLongArray(BOUNDED_BUCKETS + 1);
    private volatile long maxNanos;

    public void record(long durationNanos) {
        counts.incrementAndGet(bucketOf(durationNanos));
        if (durationNanos > maxNanos) {
            maxNanos = durationNanos;
        }
    }

    static int bucketOf(long nanos) {
        if (nanos <= FIRST_BOUND_NANOS) return 0;
        int i = (int) Math.ceil(Math.log(nanos / FIRST_BOUND_NANOS) / LOG_RATIO);
        return Math.min(i, BOUNDED_BUCKETS);
    }

    static double upperBoundNanos(int bucket) {
        return FIRST_BOUND_NANOS * Math.pow(RATIO, bucket);
    }

    public Percentiles percentiles() {
        long[] snapshot = new long[counts.length()];
        long total = 0;
        for (int i = 0; i < snapshot.length; i++) {
            snapshot[i] = counts.get(i);
            total += snapshot[i];
        }
        if (total == 0) return new Percentiles(0, 0, 0, 0);
        return new Percentiles(total,
                valueAt(snapshot, total, 0.50),
                valueAt(snapshot, total, 0.95),
                valueAt(snapshot, total, 0.99));
    }

    public long[] counts() {
        long[] snapshot = new long[counts.length()];
        for (int i = 0; i < snapshot.length; i++) snapshot[i] = counts.get(i);
        return snapshot;
    }

    public static double percentileBetween(long[] before, long[] after, double quantile, long minCalls) {
        long[] delta = new long[after.length];
        long total = 0;
        for (int i = 0; i < after.length; i++) {
            delta[i] = Math.max(0, after[i] - (before == null ? 0 : before[i]));
            total += delta[i];
        }
        if (total == 0 || total < minCalls) return -1;
        long rank = (long) Math.ceil(quantile * total);
        long seen = 0;
        for (int i = 0; i < delta.length; i++) {
            seen += delta[i];
            if (seen >= rank) return toMs(i == BOUNDED_BUCKETS ? upperBoundNanos(BOUNDED_BUCKETS) : upperBoundNanos(i));
        }
        return toMs(upperBoundNanos(BOUNDED_BUCKETS));
    }

    private double valueAt(long[] snapshot, long total, double quantile) {
        long rank = (long) Math.ceil(quantile * total);
        long seen = 0;
        for (int i = 0; i < snapshot.length; i++) {
            seen += snapshot[i];
            if (seen >= rank) {
                double bound = i == BOUNDED_BUCKETS ? Double.MAX_VALUE : upperBoundNanos(i);
                return toMs(Math.min(bound, maxNanos));
            }
        }
        return toMs(maxNanos);
    }

    private static double toMs(double nanos) {
        return Math.round(nanos / 10_000.0) / 100.0;
    }

    public record Percentiles(long count, double p50Ms, double p95Ms, double p99Ms) {}
}
