package com.fischer.heimdall.connections;

import com.fischer.heimdall.connections.detect.RabbitMQConnection;
import com.fischer.heimdall.connections.detect.RedisConnection;
import com.sun.net.httpserver.HttpServer;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
@TestProfile(ConfiguredDetectorsTest.Profile.class)
class ConfiguredDetectorsTest {
    static final int MANAGEMENT_PORT = sharedFreePort("heimdall.test.rabbitmq-management-port");
    static final int AMQP_PORT = sharedFreePort("heimdall.test.rabbitmq-port");
    static final int REDIS_PORT = sharedFreePort("heimdall.test.redis-port");

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "rabbitmq-host", "localhost",
                    "rabbitmq-port", String.valueOf(AMQP_PORT),
                    "rabbitmq-username", "heimdall",
                    "rabbitmq-password", "s3cret",
                    "rabbitmq-management-port", String.valueOf(MANAGEMENT_PORT),

                    "quarkus.redis.hosts", "redis://app:hunter2@localhost:" + REDIS_PORT + "/0");
        }
    }

    static HttpServer managementApi;
    static final AtomicInteger status = new AtomicInteger(200);
    static final AtomicReference<String> lastAuthorization = new AtomicReference<>();

    static final String OVERVIEW = """
            {"management_version":"3.13.0","rabbitmq_version":"3.13.0","erlang_version":"26.2",\
            "message_stats":{"publish":10,"deliver_get":8},\
            "queue_totals":{"messages":2,"messages_ready":1},\
            "object_totals":{"connections":1,"channels":2,"queues":3}}""";

    @Inject
    RabbitMQConnection rabbit;

    @Inject
    RedisConnection redis;

    @BeforeAll
    static void startManagementApi() throws IOException {
        managementApi = HttpServer.create(new InetSocketAddress("localhost", MANAGEMENT_PORT), 0);
        managementApi.createContext("/api/overview", exchange -> {
            lastAuthorization.set(exchange.getRequestHeaders().getFirst("Authorization"));
            byte[] body = OVERVIEW.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status.get(), body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        managementApi.start();
    }

    @AfterAll
    static void stopManagementApi() {
        managementApi.stop(0);
    }

    @Test
    void rabbitReadFromManagementApi() {
        status.set(200);

        List<ConnectionInfo> found = new ArrayList<>();
        rabbit.detect(found);

        assertEquals(1, found.size());
        ConnectionInfo info = found.get(0);
        assertEquals(ConnectionStatus.UP, info.getStatus());
        assertEquals("localhost", info.getHost());
        assertEquals("3.13.0", info.getStats().get("rabbitmqVersion"));
        assertEquals("26.2", info.getStats().get("erlangVersion"));
        assertEquals("{\"messages\":2,\"messages_ready\":1}", info.getStats().get("queueTotals"));
        assertEquals("{\"connections\":1,\"channels\":2,\"queues\":3}", info.getStats().get("objectTotals"));
        assertEquals(AMQP_PORT, info.getStats().get("port"));
        assertEquals(MANAGEMENT_PORT, info.getStats().get("managementPort"));

        assertFalse(info.getStats().containsKey("rawJson"));

        String expected = "Basic " + Base64.getEncoder()
                .encodeToString("heimdall:s3cret".getBytes(StandardCharsets.UTF_8));
        assertEquals(expected, lastAuthorization.get());
    }

    @Test
    void rabbitIsUpWhenTheApiRefusesButTheBrokerAnswers() throws IOException {
        status.set(401);

        try (ServerSocket broker = new ServerSocket(AMQP_PORT)) {
            List<ConnectionInfo> found = new ArrayList<>();
            rabbit.detect(found);

            assertEquals(1, found.size());
            assertEquals(ConnectionStatus.UP, found.get(0).getStatus());
            assertEquals(Map.of("host", "localhost", "port", AMQP_PORT), found.get(0).getStats());
        }
    }

    @Test
    void rabbitIsDownWhenNothingAnswers() {
        status.set(401);

        List<ConnectionInfo> found = new ArrayList<>();
        rabbit.detect(found);

        assertEquals(1, found.size());
        assertEquals(ConnectionStatus.DOWN, found.get(0).getStatus());
    }

    @Test
    void redisIsUpWhenItAnswersPing() throws Exception {
        try (FakeRedis server = new FakeRedis("-NOAUTH Authentication required\r\n")) {
            ConnectionInfo info = single(redis::detect);

            assertEquals("Redis", info.getTechnology());
            assertEquals(ConnectionStatus.UP, info.getStatus(), "any RESP reply means the server is up");
            assertEquals("localhost:" + REDIS_PORT, info.getHost());
            assertEquals(REDIS_PORT, info.getStats().get("port"));
            assertTrue(server.received().startsWith("PING"));
            assertFalse(info.toString().contains("hunter2"));
            assertFalse(String.valueOf(info.getStats()).contains("hunter2"));
        }
    }

    @Test
    void redisIsDownWhenNothingAnswers() {
        ConnectionInfo info = single(redis::detect);

        assertEquals(ConnectionStatus.DOWN, info.getStatus());
        assertEquals("localhost:" + REDIS_PORT, info.getHost());
    }

    private static ConnectionInfo single(java.util.function.Consumer<List<ConnectionInfo>> detector) {
        List<ConnectionInfo> found = new ArrayList<>();
        detector.accept(found);
        assertEquals(1, found.size());
        return found.get(0);
    }

    static final class FakeRedis implements AutoCloseable {
        private final ServerSocket server;
        private final Thread thread;
        private final AtomicReference<String> received = new AtomicReference<>("");

        FakeRedis(String reply) throws IOException {
            server = new ServerSocket(REDIS_PORT);
            thread = new Thread(() -> {
                try (Socket client = server.accept()) {
                    byte[] buf = new byte[64];
                    int n = client.getInputStream().read(buf);
                    received.set(n > 0 ? new String(buf, 0, n, StandardCharsets.US_ASCII) : "");
                    client.getOutputStream().write(reply.getBytes(StandardCharsets.US_ASCII));
                } catch (IOException ignored) {
                }
            });
            thread.start();
        }

        String received() throws InterruptedException {
            thread.join(2000);
            return received.get();
        }

        @Override
        public void close() throws IOException {
            server.close();
        }
    }

    private static int sharedFreePort(String property) {
        return Integer.parseInt((String) System.getProperties()
                .computeIfAbsent(property, k -> String.valueOf(freePort())));
    }

    private static int freePort() {
        try (ServerSocket socket = new ServerSocket(0)) {
            return socket.getLocalPort();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
