package com.fischer.heimdall.metrics;


import java.lang.management.ThreadInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Turns the JVM's cumulative counters into rates between two samples: CPU per thread
 * ("which threads are burning CPU right now") and bytes allocated per second.
 *
 * The first sample has nothing to compare with and reports nothing. Any caller may
 * sample (the collector, a REST call): the rates are over the wall time since the
 * previous sample, whoever took it.
 */
public class ThreadCpuSampler {

    public static final int TOP = 10;

    // null: this JVM
    private volatile com.fischer.heimdall.jvm.JvmSource source;

    public ThreadCpuSampler() {}

    public ThreadCpuSampler(com.fischer.heimdall.jvm.JvmSource source) {
        this.source = source;
    }

    private com.sun.management.ThreadMXBean threads() {
        return (source != null ? source : com.fischer.heimdall.jvm.JvmSources.LOCAL).threads();
    }

    private Map<Long, Long> previousCpu = Map.of();
    private long previousCpuAt;
    private long previousAllocated = -1;
    private long previousAllocatedAt;

    /** The busiest threads since the previous call, most CPU first; only those that used any. */
    public synchronized List<ThreadCpu> top(long[] ids, ThreadInfo[] infos) {
        if (!threads().isThreadCpuTimeSupported() || !threads().isThreadCpuTimeEnabled()) return List.of();

        long now = System.nanoTime();
        long[] cpu = threads().getThreadCpuTime(ids);
        long elapsed = now - previousCpuAt;

        Map<Long, Long> current = new HashMap<>(ids.length * 2);
        List<ThreadCpu> busy = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            if (cpu[i] < 0) continue;   // thread ended or not measurable
            current.put(ids[i], cpu[i]);
            Long before = previousCpu.get(ids[i]);
            if (before == null || previousCpuAt == 0 || elapsed <= 0) continue;
            double percent = Math.round((cpu[i] - before) * 1000.0 / elapsed) / 10.0;
            if (percent <= 0) continue;
            ThreadInfo info = i < infos.length ? infos[i] : null;
            busy.add(new ThreadCpu(ids[i],
                    info != null ? info.getThreadName() : "#" + ids[i],
                    info != null ? info.getThreadState().name() : "UNKNOWN",
                    Math.min(percent, 100.0)));
        }
        previousCpu = current;
        previousCpuAt = now;

        busy.sort(Comparator.comparingDouble(ThreadCpu::cpuPercent).reversed());
        return busy.size() > TOP ? List.copyOf(busy.subList(0, TOP)) : busy;
    }

    /**
     * MB allocated per second since the previous call, or null when unknown (first call,
     * or the JVM doesn't count allocations). Counts live threads only, so a burst of
     * threads that ended in between can make one reading low; never negative.
     */
    public synchronized Double allocationRateMbPerSec() {
        long allocated;
        try {
            if (!threads().isThreadAllocatedMemorySupported() || !threads().isThreadAllocatedMemoryEnabled()) return null;
            allocated = threads().getTotalThreadAllocatedBytes();
        } catch (UnsupportedOperationException e) {
            return null;
        }
        if (allocated < 0) return null;

        long now = System.nanoTime();
        Double rate = null;
        if (previousAllocated >= 0 && now > previousAllocatedAt) {
            double seconds = (now - previousAllocatedAt) / 1e9;
            double mb = Math.max(0, allocated - previousAllocated) / 1024.0 / 1024.0;
            rate = Math.round(mb / seconds * 10.0) / 10.0;
        }
        previousAllocated = allocated;
        previousAllocatedAt = now;
        return rate;
    }
}
