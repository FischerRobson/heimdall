package com.fischer.heimdall.hub;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The hub: reads a few fixed endpoints of each instance (metrics, endpoint stats, alerts,
 * version) in parallel and puts them side by side. Never forwards arbitrary paths, so
 * the hub can't be used to reach anything but those reads.
 */
@ApplicationScoped
public class HubService {

    private static final Logger LOG = Logger.getLogger(HubService.class);
    static final Duration TIMEOUT = Duration.ofSeconds(3);
    static final long CACHE_MS = 2_000;

    @Inject
    Instance<InstanceProvider> providers;

    @Inject
    ObjectMapper mapper;

    private final HttpClient http = HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();

    private volatile List<InstanceSummary> cached = List.of();
    private volatile long cachedAt;

    public List<HubInstance> instances() {
        Map<String, HubInstance> byName = new LinkedHashMap<>();
        for (InstanceProvider provider : providers) {
            try {
                for (HubInstance i : provider.instances()) byName.putIfAbsent(i.name(), i);
            } catch (RuntimeException e) {
                LOG.debugv(e, "an instance provider failed");
            }
        }
        return new ArrayList<>(byName.values());
    }

    public synchronized List<InstanceSummary> summaries() {
        long now = System.currentTimeMillis();
        if (now - cachedAt < CACHE_MS) return cached;
        List<CompletableFuture<InstanceSummary>> pending = instances().stream()
                .map(i -> CompletableFuture.supplyAsync(() -> summarize(i, now)))
                .toList();
        List<InstanceSummary> result = pending.stream().map(CompletableFuture::join)
                .sorted(Comparator.comparing(InstanceSummary::name))
                .toList();
        cached = result;
        cachedAt = now;
        return result;
    }

    InstanceSummary summarize(HubInstance instance, long now) {
        try {
            JsonNode metrics = get(instance, "metrics");
            JsonNode endpoints = get(instance, "endpoints/stats");
            JsonNode alerts = optional(instance, "alerts");
            JsonNode health = optional(instance, "health");

            double rps = 0, calls = 0, errors = 0, worst = -1;
            String worstEndpoint = null;
            for (JsonNode e : endpoints.path("endpoints")) {
                double r = e.path("requestsPerSecond").asDouble();
                rps += r;
                calls += r;
                errors += r * e.path("errorRatePct").asDouble() / 100.0;
                double p95 = e.path("p95Ms").asDouble(-1);
                if (p95 > worst) {
                    worst = p95;
                    worstEndpoint = e.path("httpMethod").asText() + " " + e.path("route").asText();
                }
            }
            int firing = 0;
            if (alerts != null) {
                for (JsonNode a : alerts.path("active")) if ("firing".equals(a.path("status").asText())) firing++;
            }
            return new InstanceSummary(instance.name(), instance.url(), instance.source(), instance.labels(),
                    "up", null, now,
                    number(metrics.path("memoryInfo").path("percentage")),
                    number(metrics.path("cpuInfo").path("processCpuLoad")),
                    metrics.path("threadInfo").path("threadCount").isNumber() ? metrics.path("threadInfo").path("threadCount").asInt() : null,
                    metrics.path("jvmInfo").path("uptime").asText(null),
                    health == null ? null : health.path("version").asText(null),
                    round(rps), worst < 0 ? null : round(worst), worstEndpoint,
                    calls == 0 ? 0.0 : round(errors * 100.0 / calls),
                    alerts == null ? null : firing);
        } catch (Unauthorized e) {
            return failed(instance, now, "unauthorized", "the hub's token (heimdall.hub.token) is not accepted there");
        } catch (Exception e) {
            return failed(instance, now, "down", e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
        }
    }

    private static InstanceSummary failed(HubInstance i, long now, String status, String error) {
        return new InstanceSummary(i.name(), i.url(), i.source(), i.labels(), status, error, now,
                null, null, null, null, null, null, null, null, null, null);
    }

    private static final class Unauthorized extends Exception {}

    private JsonNode get(HubInstance instance, String api) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(instance.url() + "/heimdall/api/" + api))
                .timeout(TIMEOUT)
                .header("Accept", "application/json");
        if (instance.token() != null) request.header("Authorization", "Bearer " + instance.token());
        HttpResponse<String> response = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
        if (response.statusCode() == 401 || response.statusCode() == 403) throw new Unauthorized();
        if (response.statusCode() != 200) throw new IllegalStateException("HTTP " + response.statusCode() + " from /heimdall/api/" + api);
        return mapper.readTree(response.body());
    }

    /** Endpoints an older Heimdall may not have. */
    private JsonNode optional(HubInstance instance, String api) {
        try {
            return get(instance, api);
        } catch (Exception e) {
            return null;
        }
    }

    private static Double number(JsonNode node) {
        return node.isNumber() ? round(node.asDouble()) : null;
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
