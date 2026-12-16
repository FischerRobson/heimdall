package com.fischer.heimdall.alerts;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.runtime.ShutdownEvent;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Posts alerts that fire or resolve to heimdall.alert.webhook.url, as Heimdall's JSON or
 * as a Slack message (heimdall.alert.webhook.format=json|slack). Runs on its own thread,
 * retries with backoff and drops what it can't keep up with: a slow or broken webhook
 * never holds up the metrics collection.
 *
 * The URL often carries a secret (Slack's does): it is never logged, only its host.
 */
@ApplicationScoped
public class AlertNotifier {

    private static final Logger LOG = Logger.getLogger(AlertNotifier.class);
    static final int MAX_QUEUED = 100;
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private URI url;
    private boolean slack;
    private String application;
    private long[] retryDelaysMs = {2_000, 10_000, 30_000};
    private HttpClient client;
    private ScheduledExecutorService executor;
    private final AtomicInteger queued = new AtomicInteger();

    @PostConstruct
    void configure() {
        var config = ConfigProvider.getConfig();
        configure(config.getOptionalValue("heimdall.alert.webhook.url", String.class).orElse(null),
                config.getOptionalValue("heimdall.alert.webhook.format", String.class).orElse("json"),
                config.getOptionalValue("quarkus.application.name", String.class).orElse("application"));
    }

    // for tests
    void configure(String webhookUrl, String format, String applicationName, long... retryDelays) {
        this.url = webhookUrl == null || webhookUrl.isBlank() ? null : URI.create(webhookUrl.trim());
        if (url != null && !"http".equals(url.getScheme()) && !"https".equals(url.getScheme())) {
            LOG.warnv("heimdall.alert.webhook.url must be http(s); alerts won't be sent");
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
            LOG.debugv("alert webhook backlog full, dropping {0}", alert.id());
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
            // 4xx other than 429 won't get better by retrying
            boolean retriable = failure != null || response.statusCode() == 429 || response.statusCode() >= 500;
            if (ok || !retriable || attempt >= retryDelaysMs.length || executor.isShutdown()) {
                queued.decrementAndGet();
                if (!ok) {
                    LOG.warnv("could not deliver an alert to the webhook at {0}: {1}", url.getHost(),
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
        payload.put("status", alert.status());
        payload.put("rule", alert.rule());
        payload.put("subject", alert.subject());
        payload.put("value", alert.value());
        payload.put("threshold", alert.threshold());
        payload.put("unit", alert.unit());
        payload.put("message", alert.message());
        payload.put("startedAt", alert.startedAt());
        payload.put("firedAt", alert.firedAt());
        payload.put("resolvedAt", alert.resolvedAt());
        return payload;
    }

    Map<String, Object> slackMessage(Alert alert) {
        boolean firing = "firing".equals(alert.status());
        String text = (firing ? ":rotating_light: *[FIRING]* " : ":white_check_mark: *[RESOLVED]* ")
                + "*" + escape(application) + "* — " + escape(alert.message());
        return Map.of("text", text, "blocks", List.of(Map.of("type", "section",
                "text", Map.of("type", "mrkdwn", "text", text))));
    }

    // Slack reads <...> as links and mentions
    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
