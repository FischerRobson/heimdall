package com.fischer.heimdall.metrics;

import com.fischer.heimdall.history.MetricsSnapshot;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.websockets.next.BasicWebSocketConnector;
import io.quarkus.websockets.next.WebSocketClientConnection;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class MetricsSocketTest {

    @Inject
    BasicWebSocketConnector connector;

    @Inject
    MetricsBroadcaster broadcaster;

    @Inject
    MetricsService metricsService;

    @TestHTTPResource("/")
    URI baseUri;

    @Test
    void sendsHistoryOnConnectAndThenEachBroadcast() throws Exception {
        LinkedBlockingQueue<String> messages = new LinkedBlockingQueue<>();
        WebSocketClientConnection connection = connector
                .baseUri(baseUri)
                .path("/heimdall/ws/metrics")
                .onTextMessage((c, message) -> messages.add(message))
                .connectAndAwait();
        try {
            String history = messages.poll(5, TimeUnit.SECONDS);
            assertNotNull(history, "the stored history is sent on connect");
            assertTrue(history.startsWith("["), history);

            // returns without waiting for the client — the push arrives on its own
            broadcaster.broadcast(new MetricsSnapshot(metricsService.getMetrics()));

            String pushed = messages.poll(5, TimeUnit.SECONDS);
            assertNotNull(pushed, "a broadcast snapshot reaches the client");
            assertTrue(pushed.contains("\"memoryInfo\""), pushed);
        } finally {
            connection.closeAndAwait();
        }
    }
}
