package com.fischer.heimdall.alerts;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.ShutdownEvent;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import lombok.extern.jbosslog.JBossLog;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

@ApplicationScoped
@JBossLog
public class AlertNotifier {
    static final int MAX_QUEUED = 100;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    @ConfigProperty(name = "heimdall.alert.webhook.url")
    Optional<String> webhookUrl;

    @ConfigProperty(name = "heimdall.alert.webhook.format", defaultValue = "json")
    String webhookFormat;

    @ConfigProperty(name = "quarkus.application.name", defaultValue = "application")
    String applicationName;

    private URI url;
    private boolean slack;
    private String application;
    private long[] retryDelaysMs = {2_000, 10_000, 30_000};
    private HttpClient client;
    private ScheduledExecutorService executor;
    private final AtomicInteger queued = new AtomicInteger();

    @PostConstruct
    void configure() {
        configure(webhookUrl.orElse(null), webhookFormat, applicationName);
    }

    void configure(String webhookUrl, String format, String applicationName, long... retryDelays) {
        this.url = webhookUrl == null || webhookUrl.isBlank() ? null : URI.create(webhookUrl.trim());
        if (url != null && !"http".equals(url.getScheme()) && !"https".equals(url.getScheme())) {
            log.warnv("heimdall.alert.webhook.url must be http(s); alerts won't be sent");
            url = null;
        }
        this.slack = "slack".equalsIgnoreCase(format);
        this.application = applicationName;
        if (retryDelays.length > 0) this.retryDelaysMs = retryDelays;
        if (url != null) {
            client = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            executor = Executors.newSingleThreadScheduledExecutor(r -> {
                Thread t = new Thread(r, "heimdall-alert-webhook");
                t.setDaemon(true);
                return t;
            });
        }
    }

    void onStop(@Observes ShutdownEvent event) {
        if (executor != null) executor.shutdownNow();
    }

    public boolean isConfigured() {
        return url != null;
    }

    public void notify(Alert alert) {
        if (url == null) return;
        if (queued.incrementAndGet() > MAX_QUEUED) {
            queued.decrementAndGet();
            log.debugv("alert webhook backlog full, dropping {0}", alert.getId());
            return;
        }
        String body;
        try {
            body = MAPPER.writeValueAsString(slack ? slackMessage(alert) : payload(alert));
        } catch (Exception e) {
            queued.decrementAndGet();
            return;
        }
        executor.execute(() -> send(body, 0));
    }

    private void send(String body, int attempt) {
        HttpRequest request = HttpRequest.newBuilder(url)
                .timeout(Duration.ofSeconds(10))
                .header("Content-Type", "application/json")
                .header("User-Agent", "heimdall-alerts")
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();
        client.sendAsync(request, HttpResponse.BodyHandlers.discarding()).whenComplete((response, failure) -> {
            boolean ok = failure == null && response.statusCode() / 100 == 2;

            boolean retriable = failure != null || response.statusCode() == 429 || response.statusCode() >= 500;
            if (ok || !retriable || attempt >= retryDelaysMs.length || executor.isShutdown()) {
                queued.decrementAndGet();
                if (!ok) {
                    log.warnv("could not deliver an alert to the webhook at {0}: {1}", url.getHost(),
                            failure != null ? failure.getClass().getSimpleName() : "HTTP " + response.statusCode());
                }
                return;
            }
            executor.schedule(() -> send(body, attempt + 1), retryDelaysMs[attempt], TimeUnit.MILLISECONDS);
        });
    }

    Map<String, Object> payload(Alert alert) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("source", "heimdall");
        payload.put("application", application);
        payload.put("status", alert.getStatus());
        payload.put("rule", alert.getRule());
        payload.put("subject", alert.getSubject());
        payload.put("value", alert.getValue());
        payload.put("threshold", alert.getThreshold());
        payload.put("unit", alert.getUnit());
        payload.put("message", alert.getMessage());
        payload.put("startedAt", alert.getStartedAt());
        payload.put("firedAt", alert.getFiredAt());
        payload.put("resolvedAt", alert.getResolvedAt());
        return payload;
    }

    Map<String, Object> slackMessage(Alert alert) {
        boolean firing = "firing".equals(alert.getStatus());
        String text = (firing ? ":rotating_light: *[FIRING]* " : ":white_check_mark: *[RESOLVED]* ")
                + "*" + escape(application) + "* — " + escape(alert.getMessage());
        return Map.of("text", text, "blocks", List.of(Map.of("type", "section",
                "text", Map.of("type", "mrkdwn", "text", text))));
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
