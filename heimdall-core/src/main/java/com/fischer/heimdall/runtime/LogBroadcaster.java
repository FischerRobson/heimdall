package com.fischer.heimdall.runtime;

import io.quarkus.websockets.next.OpenConnections;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.List;

@ApplicationScoped
@RequiredArgsConstructor
public class LogBroadcaster {
    private final OpenConnections openConnections;

    public void broadcast(List<LogEntry> batch) {
        openConnections.findByEndpointId(LogSocket.ENDPOINT_ID).stream()
                .findAny()

                .ifPresent(connection -> connection.broadcast().sendText(batch)
                        .subscribe().with(ignored -> {}, ignored -> {}));
    }
}
