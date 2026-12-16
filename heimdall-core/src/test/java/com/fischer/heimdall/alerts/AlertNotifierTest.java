package com.fischer.heimdall.alerts;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static com.fischer.heimdall.profiling.Poll.until;
import static org.junit.jupiter.api.Assertions.*;

class AlertNotifierTest {

    private HttpServer server;
    private final List<String> bodies = new CopyOnWriteArrayList<>();
    private final AtomicInteger failuresLeft = new AtomicInteger();
    private volatile int failureStatus = 500;
    private final AtomicInteger attempts = new AtomicInteger();

    private static final Alert FIRING = new Alert("a1", "heap", "", "firing", 97, 90, "%",
            "heap used is 97% (threshold 90%) <@here>", 1, 2, 0);

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/hook", exchange -> {
            attempts.incrementAndGet();
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            int status = failuresLeft.getAndDecrement() > 0 ? failureStatus : 200;
            if (status == 200) bodies.add(body);
            exchange.sendResponseHeaders(status, -1);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private AlertNotifier notifier(String format) {
        AlertNotifier notifier = new AlertNotifier();
        notifier.configure("http://127.0.0.1:" + server.getAddress().getPort() + "/hook", format, "orders", 50, 50, 50);
        return notifier;
    }

    @Test
    void postsTheAlertAsJson() throws Exception {
        notifier("json").notify(FIRING);
        until(5000, () -> bodies.size() == 1);
        JsonNode body = new ObjectMapper().readTree(bodies.get(0));
        assertEquals("heimdall", body.get("source").asText());
        assertEquals("orders", body.get("application").asText());
        assertEquals("firing", body.get("status").asText());
        assertEquals(97, body.get("value").asDouble());
    }

    @Test
    void slackFormatEscapesMentions() throws Exception {
        notifier("slack").notify(FIRING);
        until(5000, () -> bodies.size() == 1);
        String text = new ObjectMapper().readTree(bodies.get(0)).get("text").asText();
        assertTrue(text.contains("[FIRING]"));
        assertTrue(text.contains("&lt;@here&gt;"), text);
    }

    @Test
    void retriesServerErrors() throws Exception {
        failuresLeft.set(2);
        notifier("json").notify(FIRING);
        until(5000, () -> bodies.size() == 1);
        assertEquals(3, attempts.get());
    }

    @Test
    void doesNotRetryAClientError() throws Exception {
        failuresLeft.set(1);
        failureStatus = 404;
        notifier("json").notify(FIRING);
        until(5000, () -> attempts.get() == 1);
        Thread.sleep(300);
        assertEquals(1, attempts.get());
        assertTrue(bodies.isEmpty());
    }

    @Test
    void withoutAUrlNothingIsSent() {
        AlertNotifier notifier = new AlertNotifier();
        notifier.configure(null, "json", "orders");
        assertFalse(notifier.isConfigured());
        notifier.notify(FIRING);
        notifier.configure("file:///etc/passwd", "json", "orders");
        assertFalse(notifier.isConfigured());
    }
}
