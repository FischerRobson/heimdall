package com.fischer.heimdall.live;

import io.quarkus.websockets.next.OnClose;
import io.quarkus.websockets.next.OnTextMessage;
import io.quarkus.websockets.next.WebSocket;
import io.quarkus.websockets.next.WebSocketConnection;
import lombok.RequiredArgsConstructor;

import java.util.List;

@WebSocket(path = "/heimdall/ws/live", endpointId = LiveSocket.ENDPOINT_ID)
@RequiredArgsConstructor
public class LiveSocket {
    public static final String ENDPOINT_ID = "heimdall-live";

    private final LiveHub hub;

    @OnTextMessage
    void onMessage(SubscribeRequest message, WebSocketConnection connection) {
        hub.subscribe(connection, message == null ? null : message.getSubscribe());
    }

    @OnClose
    void onClose(WebSocketConnection connection) {
        hub.forget(connection.id());
    }
}
