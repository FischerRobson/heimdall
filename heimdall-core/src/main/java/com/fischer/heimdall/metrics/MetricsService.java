package com.fischer.heimdall.metrics;

import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.tracing.HeimdallMonitor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
@HeimdallMonitor
public class MetricsService extends JvmMetricsReader {
    @Inject
    GcEventListener gcEvents;

    @Inject
    void wire(JvmSource source, ThreadCpuSampler threadCpuSampler, ContainerLimitsReader containerLimitsReader) {
        this.source = source;
        this.threadCpuSampler = threadCpuSampler;
        this.containerLimitsReader = containerLimitsReader;
    }

    @Override
    protected GcActivity gcActivity(Double allocationRateMbPerSec) {
        return gcEvents == null ? null : gcEvents.lastMinute(allocationRateMbPerSec);
    }
}
