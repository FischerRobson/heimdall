package com.fischer.heimdall.metrics;





import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.jvm.JvmSources;

import java.lang.management.ThreadInfo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ThreadCpuSampler {
    public static final int TOP = 10;

    private volatile JvmSource source;

    public ThreadCpuSampler() {}

    public ThreadCpuSampler(JvmSource source) {
        this.source = source;
    }

    private com.sun.management.ThreadMXBean threads() {
        return (source != null ? source : JvmSources.LOCAL).threads();
    }

    private Map<Long, Long> previousCpu = Map.of();
    private long previousCpuAt;
    private long previousAllocated = -1;
    private long previousAllocatedAt;

    public synchronized List<ThreadCpu> top(long[] ids, ThreadInfo[] infos) {
        if (!threads().isThreadCpuTimeSupported() || !threads().isThreadCpuTimeEnabled()) return List.of();

        long now = System.nanoTime();
        long[] cpu = threads().getThreadCpuTime(ids);
        long elapsed = now - previousCpuAt;

        Map<Long, Long> current = new HashMap<>(ids.length * 2);
        List<ThreadCpu> busy = new ArrayList<>();
        for (int i = 0; i < ids.length; i++) {
            if (cpu[i] < 0) continue;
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

        busy.sort(Comparator.comparingDouble(ThreadCpu::getCpuPercent).reversed());
        return busy.size() > TOP ? List.copyOf(busy.subList(0, TOP)) : busy;
    }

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
