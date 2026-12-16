package com.fischer.heimdall.live;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.history.MetricsSnapshot;
import com.fischer.heimdall.metrics.MetricsService;
import io.quarkus.test.common.http.TestHTTPResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.websockets.next.BasicWebSocketConnector;
import io.quarkus.websockets.next.WebSocketClientConnection;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class LiveSocketTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Inject
    BasicWebSocketConnector connector;

    @Inject
    LiveHub hub;

    @Inject
    MetricsService metrics;

    @Inject
    EventLog events;

    @TestHTTPResource("/")
    URI baseUri;

    private final LinkedBlockingQueue<JsonNode> messages = new LinkedBlockingQueue<>();

    private WebSocketClientConnection connect() {
        return connector.baseUri(baseUri).path("/heimdall/ws/live")
                .onTextMessage((c, message) -> {
                    try {
                        messages.add(MAPPER.readTree(message));
                    } catch (Exception e) {
                        throw new IllegalStateException(e);
                    }
                })
                .connectAndAwait();
    }

    /** The first message on the channel that matches, wherever it is among the others. */
    private JsonNode next(String channel, boolean initial) throws InterruptedException {
        return next(channel, initial, m -> true);
    }

    private JsonNode next(String channel, boolean initial, java.util.function.Predicate<JsonNode> matches)
            throws InterruptedException {
        long deadline = System.currentTimeMillis() + 8000;
        while (System.currentTimeMillis() < deadline) {
            for (JsonNode m : messages) {
                if (channel.equals(m.get("channel").asText()) && m.get("initial").asBoolean() == initial && matches.test(m)) {
                    messages.remove(m);
                    return m;
                }
            }
            Thread.sleep(50);
        }
        fail("no " + (initial ? "initial " : "") + channel + " message; got " + messages);
        return null;
    }

    @Test
    void subscribingSendsTheCurrentStateThenUpdates() throws Exception {
        WebSocketClientConnection connection = connect();
        try {
            connection.sendTextAndAwait("{\"subscribe\":[\"metrics\",\"errors\",\"alerts\",\"endpoints\"]}");
            assertTrue(next("metrics", true).get("data").isArray(), "the history first");
            assertTrue(next("alerts", true).get("data").has("rules"));
            assertTrue(next("errors", true).get("data").isArray());
            assertTrue(next("endpoints", true).get("data").get("endpoints").isArray());

            hub.collected(new MetricsSnapshot(metrics.getMetrics()));
            assertTrue(next("metrics", false).get("data").has("metrics"));

            // errors are pushed when they change
            given().get("/sample/boom").then().statusCode(500);
            hub.collected(new MetricsSnapshot(metrics.getMetrics()));
            next("errors", false, m -> m.get("data").toString().contains("IllegalStateException"));
        } finally {
            connection.closeAndAwait();
        }
    }

    @Test
    void newTracesAndEventsArriveInBatches() throws Exception {
        WebSocketClientConnection connection = connect();
        try {
            connection.sendTextAndAwait("{\"subscribe\":[\"traces\",\"events\"]}");
            next("traces", true);
            next("events", true);
            Thread.sleep(1200);   // let the flush take its cursors

            given().get("/sample/hello?name=live").then().statusCode(200);
            events.record("test", "live event");

            next("traces", false, m -> m.get("data").toString().contains("/sample/hello"));
            next("events", false, m -> m.get("data").toString().contains("live event"));
        } finally {
            connection.closeAndAwait();
        }
    }

    @Test
    void channelsNotSubscribedAreNotSent() throws Exception {
        WebSocketClientConnection connection = connect();
        try {
            connection.sendTextAndAwait("{\"subscribe\":[\"alerts\"]}");
            next("alerts", true);
            hub.collected(new MetricsSnapshot(metrics.getMetrics()));
            Thread.sleep(500);
            for (JsonNode m : List.copyOf(messages)) {
                assertEquals("alerts", m.get("channel").asText(), "got " + m.get("channel"));
            }
            // unknown channels are ignored, not an error
            connection.sendTextAndAwait("{\"subscribe\":[\"nope\",\"metrics\"]}");
            next("metrics", true);
        } finally {
            connection.closeAndAwait();
        }
    }
}
