package com.fischer.heimdall.metrics;

import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.jvm.JvmSources;
import com.fischer.heimdall.utils.ByteConverter;
import com.fischer.heimdall.utils.TimeConverter;

import java.lang.management.*;
import java.lang.management.ThreadInfo;
import java.util.*;

/**
 * Reads the dashboard's metrics from a JVM through its {@link JvmSource}: heap, GC, threads,
 * CPU, pools and buffers, classes and file descriptors. The framework integrations
 * (heimdall-core's MetricsService, the Spring Boot starter) wire the source and the helpers.
 */
public class JvmMetricsReader {

    // null: this JVM
    protected JvmSource source;
    // null: no top threads, allocation rate or GC activity
    protected ThreadCpuSampler threadCpuSampler;
    // null: no container limits
    protected ContainerLimitsReader containerLimitsReader;

    public JvmMetricsReader() {}

    public JvmMetricsReader(JvmSource source, ThreadCpuSampler threadCpuSampler, ContainerLimitsReader containerLimitsReader) {
        this.source = source;
        this.threadCpuSampler = threadCpuSampler;
        this.containerLimitsReader = containerLimitsReader;
    }

    protected JvmSource jvm() {
        return source != null ? source : JvmSources.LOCAL;
    }

    /** The last minute of GC, given the allocation rate; null when the integration doesn't track it. */
    protected GcActivity gcActivity(Double allocationRateMbPerSec) {
        return null;
    }

    public MemoryInfo getMemoryInfo() {
        MemoryMXBean memoryMXBean = jvm().memory();
        MemoryUsage memoryUsage = memoryMXBean.getHeapMemoryUsage();

        MemoryInfo memoryInfo = new MemoryInfo();

        memoryInfo.setInitialMemory(ByteConverter.toMegabytes(memoryUsage.getInit()));
        memoryInfo.setInUsage(ByteConverter.toMegabytes(memoryUsage.getUsed()));
        memoryInfo.setCommitted(ByteConverter.toMegabytes(memoryUsage.getCommitted()));
        // getMax() is -1 when no max heap is defined — fall back to committed so the
        // percentage stays meaningful instead of going negative
        long max = memoryUsage.getMax() > 0 ? memoryUsage.getMax() : memoryUsage.getCommitted();
        memoryInfo.setMaxAllowed(ByteConverter.toMegabytes(max));

        // rounded arithmetically — String.format is locale-dependent ("45,3" in pt_BR)
        // and made Double.parseDouble throw
        double percentage = max > 0 ? (double) memoryUsage.getUsed() / max * 100 : 0.0;
        memoryInfo.setPercentage(Math.round(percentage * 10.0) / 10.0);

        return memoryInfo;
    }

    private GarbageCollectorInfo getGarbageCollectorInfo() {
        List<GarbageCollectorMXBean> garbageCollectorMXBeans = jvm().garbageCollectors();
        GarbageCollectorInfo garbageCollectorInfo = new GarbageCollectorInfo();
        for (GarbageCollectorMXBean gc: garbageCollectorMXBeans) {
            GarbageCollector garbageCollector = new GarbageCollector();
            garbageCollector.setName(gc.getName());
            garbageCollector.setCollectionTime(gc.getCollectionTime() == -1 ? 0 : gc.getCollectionTime());
            garbageCollector.setCollectionCount(gc.getCollectionCount() == -1 ? 0 : gc.getCollectionCount());
            garbageCollectorInfo.addGarbageCollector(garbageCollector);
        }
        return garbageCollectorInfo;
    }

    private com.fischer.heimdall.metrics.ThreadInfo getThreadInfo(long[] ids, ThreadInfo[] infos) {
        ThreadMXBean threadMXBean = jvm().threads();

        int blocked = 0;
        int waiting = 0;
        int timedWaiting = 0;

        for (ThreadInfo threadInfo : infos) {
            if (threadInfo == null) continue;
            Thread.State state = threadInfo.getThreadState();
            if (state == Thread.State.BLOCKED){
                blocked++;
            } else if (state == Thread.State.TIMED_WAITING) {
                timedWaiting++;
            } else if (state == Thread.State.WAITING) {
                waiting++;
            }
        }

        com.fischer.heimdall.metrics.ThreadInfo metricsThreadInfo = new com.fischer.heimdall.metrics.ThreadInfo();
        metricsThreadInfo.setThreadCount(threadMXBean.getThreadCount());
        metricsThreadInfo.setThreadBlocked(blocked);
        metricsThreadInfo.setThreadWaiting(waiting);
        metricsThreadInfo.setThreadTimedWaiting(timedWaiting);
        metricsThreadInfo.setThreadPeak(threadMXBean.getPeakThreadCount());

        return metricsThreadInfo;
    }

    private CpuInfo getCPUInfo() {
        com.sun.management.OperatingSystemMXBean osMXBean =
                jvm().os();

        double processCpu = osMXBean.getProcessCpuLoad();
        double systemCpu = osMXBean.getCpuLoad();
        double systemCpuPercent = systemCpu < 0 ? 0.0 : Math.round(systemCpu * 1000.0) / 10.0;

        CpuInfo cpuInfo = new CpuInfo();
        cpuInfo.setSystemCpuLoad(systemCpuPercent);

        cpuInfo.setProcessCpuLoad(processCpu == -1.0 ? 0.0 : Math.round(processCpu * 1000.0) / 10.0);
        cpuInfo.setAvailableProcessors(osMXBean.getAvailableProcessors());
        cpuInfo.setTotalMemorySize(ByteConverter.toMegabytes(osMXBean.getTotalMemorySize()));
        return cpuInfo;
    }

    // the target JVM's java.version (not this process's: they differ in heimdall-standalone),
    // read once per process: the system properties are a large remote call
    private volatile long versionPid = -1;
    private volatile String version;

    private String javaVersion(RuntimeMXBean runtime) {
        long pid = runtime.getPid();
        if (pid != versionPid || version == null) {
            version = runtime.getSystemProperties().getOrDefault("java.version", runtime.getSpecVersion());
            versionPid = pid;
        }
        return version;
    }

    private JvmInfo getJvmInfo() {
        RuntimeMXBean runtimeMXBean = jvm().runtime();
        long uptimeMs = runtimeMXBean.getUptime();

        JvmInfo jvmInfo = new JvmInfo();
        jvmInfo.setJvmName(runtimeMXBean.getVmName());
        jvmInfo.setPid(runtimeMXBean.getPid());
        jvmInfo.setUptime(TimeConverter.toTime(uptimeMs));
        jvmInfo.setJavaVersion(javaVersion(runtimeMXBean));
        return jvmInfo;
    }

    public Metrics getMetrics() {
        ThreadMXBean threadMXBean = jvm().threads();
        long[] ids = threadMXBean.getAllThreadIds();
        // one call for every thread (depth 0: no stack traces), instead of one per thread
        ThreadInfo[] infos = threadMXBean.getThreadInfo(ids, 0);

        Metrics metrics = new Metrics(getMemoryInfo(), getGarbageCollectorInfo(), getThreadInfo(ids, infos),
                getCPUInfo(), getJvmInfo());
        metrics.setMemoryPools(getMemoryPools());
        metrics.setProcessInfo(getProcessInfo());
        // cgroup files are this machine's: nothing to say about a remote JVM
        if (containerLimitsReader != null && jvm().local()) metrics.setContainerLimits(containerLimitsReader.read());
        if (threadCpuSampler != null) {
            metrics.setTopThreads(threadCpuSampler.top(ids, infos));
            metrics.setGcActivity(gcActivity(threadCpuSampler.allocationRateMbPerSec()));
        }
        return metrics;
    }

    public MemoryPoolsInfo getMemoryPools() {
        MemoryUsage nonHeap = jvm().memory().getNonHeapMemoryUsage();
        double metaspaceUsed = 0;
        Double metaspaceMax = null;
        List<MemoryPoolsInfo.Pool> pools = new ArrayList<>();
        for (MemoryPoolMXBean pool : jvm().memoryPools()) {
            MemoryUsage usage = pool.getUsage();
            if (usage == null) continue;   // pool no longer valid
            Double max = usage.getMax() > 0 ? ByteConverter.toMegabytes(usage.getMax()) : null;
            pools.add(new MemoryPoolsInfo.Pool(pool.getName(), pool.getType().name(),
                    ByteConverter.toMegabytes(usage.getUsed()), ByteConverter.toMegabytes(usage.getCommitted()), max));
            if (pool.getName().equals("Metaspace")) {
                metaspaceUsed = ByteConverter.toMegabytes(usage.getUsed());
                metaspaceMax = max;
            }
        }

        double directUsed = 0;
        double directCapacity = 0;
        List<MemoryPoolsInfo.Buffer> buffers = new ArrayList<>();
        for (BufferPoolMXBean buffer : jvm().bufferPools()) {
            buffers.add(new MemoryPoolsInfo.Buffer(buffer.getName(), buffer.getCount(),
                    ByteConverter.toMegabytes(Math.max(0, buffer.getMemoryUsed())),
                    ByteConverter.toMegabytes(Math.max(0, buffer.getTotalCapacity()))));
            if (buffer.getName().equals("direct")) {
                directUsed = ByteConverter.toMegabytes(Math.max(0, buffer.getMemoryUsed()));
                directCapacity = ByteConverter.toMegabytes(Math.max(0, buffer.getTotalCapacity()));
            }
        }

        return new MemoryPoolsInfo(ByteConverter.toMegabytes(nonHeap.getUsed()),
                ByteConverter.toMegabytes(nonHeap.getCommitted()), metaspaceUsed, metaspaceMax,
                directUsed, directCapacity, pools, buffers);
    }

    public ProcessInfo getProcessInfo() {
        ClassLoadingMXBean classes = jvm().classLoading();
        Long open = null;
        Long max = null;
        var unix = jvm().unixOs();
        if (unix.isPresent()) {
            open = unix.get().getOpenFileDescriptorCount();
            max = unix.get().getMaxFileDescriptorCount();
        }
        return new ProcessInfo(classes.getLoadedClassCount(), classes.getUnloadedClassCount(),
                classes.getTotalLoadedClassCount(), open, max);
    }

    public GcResult triggerGarbageCollection() {
        MemoryInfo before = getMemoryInfo();

        long start = System.currentTimeMillis();
        System.gc();
        long durationMs = System.currentTimeMillis() - start;

        MemoryInfo after = getMemoryInfo();
        double freedMb = before.getInUsage() - after.getInUsage();

        return new GcResult(before, after, freedMb, durationMs);
    }

}
