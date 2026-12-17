package com.fischer.heimdall.metrics;

import com.fischer.heimdall.history.MetricsSnapshot;
import com.fischer.heimdall.tracing.HeimdallMonitor;
import io.quarkus.websockets.next.OpenConnections;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;

@ApplicationScoped
@RequiredArgsConstructor
@HeimdallMonitor
@JBossLog
public class MetricsBroadcaster {
    private final OpenConnections openConnections;

    public void broadcast(MetricsSnapshot snapshot) {
        openConnections.findByEndpointId(MetricsSocket.ENDPOINT_ID).stream()
                .findAny()
                .ifPresent(connection -> connection.broadcast().sendText(snapshot)
                        .subscribe().with(
                                ignored -> {},

                                failure -> log.debugf(failure, "Could not push metrics to a dashboard")));
    }
}
