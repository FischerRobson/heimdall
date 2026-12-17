package com.fischer.heimdall.metrics;

import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
public class Metrics {

    private MemoryInfo memoryInfo;
    private GarbageCollectorInfo garbageCollectorInfo;
    private ThreadInfo threadInfo;
    private CpuInfo cpuInfo;
    private JvmInfo jvmInfo;
    // non-heap, metaspace, every pool, direct/mapped buffers
    private MemoryPoolsInfo memoryPools;
    // class loading and file descriptors
    private ProcessInfo processInfo;
    // cgroup limits; all null outside a container with limits
    private ContainerLimits containerLimits;
    // busiest threads since the previous snapshot
    private List<ThreadCpu> topThreads;
    // collections over the last minute and allocation rate
    private GcActivity gcActivity;

    public Metrics(MemoryInfo memoryInfo, GarbageCollectorInfo garbageCollectorInfo, ThreadInfo threadInfo,
                   CpuInfo cpuInfo, JvmInfo jvmInfo) {
        this.memoryInfo = memoryInfo;
        this.garbageCollectorInfo = garbageCollectorInfo;
        this.threadInfo = threadInfo;
        this.cpuInfo = cpuInfo;
        this.jvmInfo = jvmInfo;
    }
}
