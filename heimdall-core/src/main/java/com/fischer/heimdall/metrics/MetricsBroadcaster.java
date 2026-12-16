package com.fischer.heimdall.metrics;

import com.fischer.heimdall.history.MetricsSnapshot;
import io.quarkus.websockets.next.OpenConnections;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;
import org.jboss.logging.Logger;
import com.fischer.heimdall.tracing.HeimdallMonitor;

@ApplicationScoped
@RequiredArgsConstructor
@HeimdallMonitor
public class MetricsBroadcaster {

    private static final Logger LOG = Logger.getLogger(MetricsBroadcaster.class);

    private final OpenConnections openConnections;

    /**
     * Fire and forget: runs on the scheduler thread, so it must not wait for the clients
     * — one slow or stalled browser used to hold up every metrics collection.
     */
    public void broadcast(MetricsSnapshot snapshot) {
        openConnections.findByEndpointId(MetricsSocket.ENDPOINT_ID).stream()
                .findAny()
                .ifPresent(connection -> connection.broadcast().sendText(snapshot)
                        .subscribe().with(
                                ignored -> {},
                                // a client that went away mid-send is normal, not an error
                                failure -> LOG.debugf(failure, "Could not push metrics to a dashboard")));
    }
}
