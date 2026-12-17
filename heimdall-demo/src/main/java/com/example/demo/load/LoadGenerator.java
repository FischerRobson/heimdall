package com.example.demo.load;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.concurrent.ThreadLocalRandom;

@ApplicationScoped
public class LoadGenerator {
    private static final Logger LOG = Logger.getLogger(LoadGenerator.class);

    @ConfigProperty(name = "demo.load.enabled", defaultValue = "false")
    boolean enabled;

    @ConfigProperty(name = "demo.load.requests-per-tick", defaultValue = "5")
    int requestsPerTick;

    @ConfigProperty(name = "quarkus.http.port", defaultValue = "8080")
    int port;

    private final HttpClient client = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .build();

    @Scheduled(every = "${demo.load.interval:1s}", delayed = "5s",
            concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void tick() {
        if (!enabled) return;
        for (int i = 0; i < requestsPerTick; i++) {
            send(nextRequest());
        }
    }

    private HttpRequest nextRequest() {
        ThreadLocalRandom random = ThreadLocalRandom.current();
        int roll = random.nextInt(100);
        if (roll < 28) return get("/orders");
        if (roll < 33) return get("/catalog");
        if (roll < 35) return get("/catalog/slow");
        if (roll < 40) return get("/orders/" + random.nextInt(1, 4) + "/shipping");
        if (roll < 45) return get("/orders/summary/" + (char) ('a' + random.nextInt(4)));
        if (roll < 75) return get("/orders/" + random.nextInt(1, 4));
        if (roll < 82) return get("/orders/" + random.nextInt(900, 1000));
        if (roll < 90) return post("{\"customer\":\"load-" + random.nextInt(1000)
                + "\",\"total\":" + random.nextInt(10, 500) + ",\"password\":\"hunter2\"}");
        if (roll < 93) return post("{\"customer\":\"\",\"total\":1}");
        if (roll < 97) return get("/orders/report");
        return get("/orders/fail");
    }

    private HttpRequest get(String path) {
        return HttpRequest.newBuilder(uri(path)).timeout(Duration.ofSeconds(5)).GET().build();
    }

    private HttpRequest post(String json) {
        return HttpRequest.newBuilder(uri("/orders"))
                .timeout(Duration.ofSeconds(5))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(json))
                .build();
    }

    private URI uri(String path) {
        return URI.create("http://localhost:" + port + path);
    }

    private void send(HttpRequest request) {
        client.sendAsync(request, HttpResponse.BodyHandlers.discarding())
                .exceptionally(e -> {
                    LOG.debugf("load request %s failed: %s", request.uri(), e.getMessage());
                    return null;
                });
    }
}
