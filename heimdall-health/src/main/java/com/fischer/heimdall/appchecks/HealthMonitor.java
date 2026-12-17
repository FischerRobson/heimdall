package com.fischer.heimdall.appchecks;

import com.fischer.heimdall.alerts.AlertRule;
import com.fischer.heimdall.alerts.AlertSource;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.runtime.ConfigResource;
import io.quarkus.scheduler.Scheduled;
import io.smallrye.health.SmallRyeHealth;
import io.smallrye.health.SmallRyeHealthReporter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.json.JsonNumber;
import jakarta.json.JsonObject;
import jakarta.json.JsonString;
import jakarta.json.JsonValue;
import lombok.RequiredArgsConstructor;
import lombok.extern.jbosslog.JBossLog;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

@ApplicationScoped
@RequiredArgsConstructor
@JBossLog
public class HealthMonitor implements AlertSource {
    static final int HISTORY = 200;

    private final SmallRyeHealthReporter reporter;

    private final HeimdallSettings settings;

    private final EventLog events;

    private final Map<String, HealthCheckState> checks = new LinkedHashMap<>();
    private final Deque<HealthChange> history = new ArrayDeque<>();
    private long readAt;

    @Scheduled(every = "${heimdall.health.interval:10s}", delay = 2, delayUnit = TimeUnit.SECONDS,
            concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void scheduled() {
        if (settings.isEnabled()) refresh();
    }

    public void refresh() {
        Map<String, List<String>> kinds = new LinkedHashMap<>();
        Map<String, JsonObject> read = new LinkedHashMap<>();
        readKind("liveness", reporter::getLiveness, kinds, read);
        readKind("readiness", reporter::getReadiness, kinds, read);
        readKind("startup", reporter::getStartup, kinds, read);
        readKind("wellness", reporter::getWellness, kinds, read);
        update(kinds, read, System.currentTimeMillis());
    }

    private static void readKind(String kind, Supplier<SmallRyeHealth> health,
                                 Map<String, List<String>> kinds, Map<String, JsonObject> read) {
        try {
            JsonObject payload = health.get().getPayload();
            for (JsonValue value : payload.getJsonArray("checks")) {
                JsonObject check = value.asJsonObject();
                String name = check.getString("name", "(unnamed)");
                kinds.computeIfAbsent(name, k -> new ArrayList<>()).add(kind);
                read.put(name, check);
            }
        } catch (RuntimeException e) {
            log.debugv(e, "could not read the {0} checks", kind);
        }
    }

    synchronized void update(Map<String, List<String>> kinds, Map<String, JsonObject> read, long now) {
        readAt = now;
        Map<String, HealthCheckState> next = new LinkedHashMap<>();
        read.forEach((name, check) -> {
            String status = check.getString("status", "DOWN");
            HealthCheckState previous = checks.get(name);
            long since = previous != null && previous.getStatus().equals(status) ? previous.getSince() : now;
            next.put(name, new HealthCheckState(name, List.copyOf(kinds.get(name)), status, data(check), since));
            if (previous == null || !previous.getStatus().equals(status)) {
                change(now, name, previous == null ? null : previous.getStatus(), status);
            }
        });

        for (String gone : checks.keySet()) {
            if (!next.containsKey(gone)) change(now, gone, checks.get(gone).getStatus(), "GONE");
        }
        checks.clear();
        checks.putAll(next);
    }

    private void change(long now, String check, String from, String to) {
        if (from == null && "UP".equals(to)) return;
        history.addFirst(new HealthChange(now, check, from, to));
        while (history.size() > HISTORY) history.removeLast();
        events.record("health", "health: " + check + " " + (from == null ? "" : from + " → ") + to);
        if ("DOWN".equals(to)) log.warnv("Heimdall: health check {0} is DOWN", check);
    }

    private static Map<String, Object> data(JsonObject check) {
        JsonObject data = check.getJsonObject("data");
        if (data == null) return Map.of();
        Map<String, Object> view = new LinkedHashMap<>();
        data.forEach((key, value) -> {
            Object plain = switch (value.getValueType()) {
                case STRING -> ((JsonString) value).getString();
                case NUMBER -> ((JsonNumber) value).numberValue();
                case TRUE -> true;
                case FALSE -> false;
                case NULL -> null;
                default -> value.toString();
            };
            if (ConfigResource.isSecretName(key)) plain = "****";
            else if (plain instanceof String text) plain = ConfigResource.maskInline(text);
            view.put(key, plain);
        });
        return view;
    }

    public synchronized List<HealthCheckState> checks() {
        return List.copyOf(checks.values());
    }

    public synchronized List<HealthChange> history() {
        return List.copyOf(history);
    }

    public synchronized long readAt() {
        return readAt;
    }

    @Override
    public AlertRule rule() {
        return AlertRule.HEALTH_DOWN;
    }

    @Override
    public synchronized Map<String, Double> readings() {
        Map<String, Double> readings = new LinkedHashMap<>();
        checks.forEach((name, state) -> readings.put(name, "UP".equals(state.getStatus()) ? 0.0 : 1.0));
        return readings;
    }
}
