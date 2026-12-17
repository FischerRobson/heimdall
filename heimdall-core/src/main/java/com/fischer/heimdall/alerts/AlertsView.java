package com.fischer.heimdall.alerts;

import jakarta.enterprise.context.ApplicationScoped;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

@ApplicationScoped
@RequiredArgsConstructor
public class AlertsView {
    private final AlertService alerts;
    private final AlertNotifier notifier;

    public Map<String, Object> snapshot() {
        List<RuleView> rules = alerts.rules().stream()
                .map(r -> new RuleView(r.rule().key(), r.rule().description(), r.rule().unit().trim(),
                        r.enabled(), r.threshold(), r.forMs()))
                .toList();
        return Map.of(
                "enabled", alerts.isEnabled(),
                "webhook", notifier.isConfigured(),
                "active", alerts.active(),
                "history", alerts.history(),
                "rules", rules);
    }

    public record RuleView(String key, String description, String unit, boolean enabled, double threshold, long forMs) {}
}
