package com.fischer.heimdall.spring;

import com.fischer.heimdall.history.MetricsSnapshot;
import com.fischer.heimdall.metrics.Metrics;
import org.apache.commons.logging.Log;
import org.apache.commons.logging.LogFactory;
import org.springframework.context.SmartLifecycle;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/** Reads the JVM every heimdall.scheduler.interval, keeps the history and feeds the live socket. */
public class HeimdallCollector implements SmartLifecycle {

    private static final Log LOG = LogFactory.getLog(HeimdallCollector.class);

    private final HeimdallState state;
    private final LiveSocketHandler live;
    private final long intervalMs;
    private ScheduledExecutorService executor;

    HeimdallCollector(HeimdallState state, LiveSocketHandler live, HeimdallProperties properties) {
        this.state = state;
        this.live = live;
        this.intervalMs = Math.max(500, properties.getScheduler().getInterval().toMillis());
    }

    void collect() {
        try {
            Metrics metrics = state.metrics.getMetrics();
            MetricsSnapshot snapshot = new MetricsSnapshot(metrics);
            state.history.add(snapshot);
            if (live != null) live.collected(snapshot);
        } catch (RuntimeException e) {
            LOG.debug("Heimdall could not read the JVM's metrics", e);
        }
    }

    @Override
    public synchronized void start() {
        executor = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "heimdall-collector");
            t.setDaemon(true);
            return t;
        });
        executor.scheduleAtFixedRate(this::collect, 0, intervalMs, TimeUnit.MILLISECONDS);
    }

    @Override
    public synchronized void stop() {
        if (executor != null) executor.shutdownNow();
        executor = null;
    }

    @Override
    public synchronized boolean isRunning() {
        return executor != null;
    }
}
