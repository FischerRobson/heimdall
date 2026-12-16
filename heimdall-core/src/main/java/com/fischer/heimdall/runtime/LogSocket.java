package com.fischer.heimdall.runtime;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import io.quarkus.websockets.next.OnOpen;
import io.quarkus.websockets.next.WebSocket;
import io.quarkus.websockets.next.WebSocketConnection;
import lombok.RequiredArgsConstructor;

import java.util.List;

/** Live log: the stored records on connect, then batches of new ones. */
@WebSocket(path = "/heimdall/ws/logs", endpointId = LogSocket.ENDPOINT_ID)
@RequiredArgsConstructor
public class LogSocket {

    public static final String ENDPOINT_ID = "heimdall-logs";

    private final LogCapture logCapture;
    private final HeimdallSettings settings;

    @OnOpen
    List<LogEntry> onOpen(WebSocketConnection connection) {
        if (!settings.isOn(Feature.LOGS)) {
            connection.close().subscribe().with(ignored -> {}, ignored -> {});
            return List.of();
        }
        return logCapture.recent();
    }
}
