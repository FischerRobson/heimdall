package com.fischer.heimdall.collectors;

import com.fischer.heimdall.history.MetricsHistory;
import com.fischer.heimdall.history.MetricsSnapshot;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.metrics.Metrics;
import com.fischer.heimdall.metrics.MetricsBroadcaster;
import com.fischer.heimdall.metrics.MetricsService;
import com.fischer.heimdall.tracing.HeimdallMonitor;

@ApplicationScoped
@RequiredArgsConstructor
@HeimdallMonitor
public class MetricsCollector {

    private final MetricsService metricsService;
    private final MetricsHistory metricsHistory;
    private final MetricsBroadcaster metricsBroadcaster;

    private final HeimdallSettings settings;
    private final com.fischer.heimdall.alerts.AlertService alerts;
    private final com.fischer.heimdall.live.LiveHub live;

    private volatile boolean failing;

    private static String rootMessage(Throwable e) {
        Throwable root = e;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        return root.getClass().getSimpleName() + (root.getMessage() == null ? "" : ": " + root.getMessage());
    }

    @Scheduled(every = "${heimdall.scheduler.interval:3s}")
    void collect() {
        if (!settings.isEnabled()) return;
        Metrics metrics;
        try {
            metrics = metricsService.getMetrics();
        } catch (RuntimeException e) {
            // a remote JVM (heimdall-standalone) that went away: say so once, not every tick
            if (!failing) org.jboss.logging.Logger.getLogger(MetricsCollector.class)
                    .warnv("Heimdall could not read the JVM''s metrics: {0}", rootMessage(e));
            failing = true;
            return;
        }
        if (failing) org.jboss.logging.Logger.getLogger(MetricsCollector.class).info("Heimdall reads the JVM's metrics again");
        failing = false;
        MetricsSnapshot metricsSnapshot = new MetricsSnapshot(metrics);
        metricsHistory.add(metricsSnapshot);
        metricsBroadcaster.broadcast(metricsSnapshot);
        alerts.evaluate(metrics);
        live.collected(metricsSnapshot);
    }

}
