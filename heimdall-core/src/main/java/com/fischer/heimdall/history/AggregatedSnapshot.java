package com.fischer.heimdall.history;

import java.time.Instant;
import java.util.Map;

/**
 * One minute of snapshots folded into average and maximum per series, for the long
 * history. Series keys match the dashboard chart's tabs: memory (heap used MB), nonheap
 * (non-heap + direct MB), cpu (system %), processCpu (%), threads, gc (GC time in the
 * minute, ms), alloc (MB/s) and pause (longest collection, ms).
 *
 * @param timestamp start of the minute
 * @param samples   snapshots in it; the newest minute is still filling up
 */
public record AggregatedSnapshot(Instant timestamp, int samples, Map<String, Stat> series) {

    public record Stat(double avg, double max) {}
}
