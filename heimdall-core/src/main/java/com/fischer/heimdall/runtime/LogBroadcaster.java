package com.fischer.heimdall.runtime;

import io.quarkus.websockets.next.OpenConnections;
import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.List;

/** Pushes batches of new log records to every open log stream. Fire and forget. */
@ApplicationScoped
@RequiredArgsConstructor
public class LogBroadcaster {

    private final OpenConnections openConnections;

    public void broadcast(List<LogEntry> batch) {
        openConnections.findByEndpointId(LogSocket.ENDPOINT_ID).stream()
                .findAny()
                // failures (a client that went away) are dropped silently: logging them
                // would feed the very stream being sent
                .ifPresent(connection -> connection.broadcast().sendText(batch)
                        .subscribe().with(ignored -> {}, ignored -> {}));
    }
}
