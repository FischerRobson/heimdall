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

    private MemoryPoolsInfo memoryPools;

    private ProcessInfo processInfo;

    private ContainerLimits containerLimits;

    private List<ThreadCpu> topThreads;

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
