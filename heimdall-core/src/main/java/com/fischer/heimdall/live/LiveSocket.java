package com.fischer.heimdall.live;

import io.quarkus.websockets.next.OnClose;
import io.quarkus.websockets.next.OnTextMessage;
import io.quarkus.websockets.next.WebSocket;
import io.quarkus.websockets.next.WebSocketConnection;
import lombok.RequiredArgsConstructor;

import java.util.List;

/**
 * One socket for everything live. The page says what it shows by sending
 * {@code {"subscribe": ["metrics", "alerts"]}} (each message replaces the previous set)
 * and gets each new channel's current state, then its updates.
 */
@WebSocket(path = "/heimdall/ws/live", endpointId = LiveSocket.ENDPOINT_ID)
@RequiredArgsConstructor
public class LiveSocket {

    public static final String ENDPOINT_ID = "heimdall-live";

    private final LiveHub hub;

    public record Subscribe(List<String> subscribe) {}

    @OnTextMessage
    void onMessage(Subscribe message, WebSocketConnection connection) {
        hub.subscribe(connection, message == null ? null : message.subscribe());
    }

    @OnClose
    void onClose(WebSocketConnection connection) {
        hub.forget(connection.id());
    }
}
