package com.fischer.heimdall.metrics;

import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.tracing.HeimdallMonitor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

/** The JVM metrics, read through the application's JvmSource (see JvmMetricsReader). */
@ApplicationScoped
@HeimdallMonitor
public class MetricsService extends JvmMetricsReader {

    // null when constructed directly (unit tests): no GC activity then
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
