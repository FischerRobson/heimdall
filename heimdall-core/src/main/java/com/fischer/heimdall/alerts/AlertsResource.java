package com.fischer.heimdall.alerts;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

@Path("/heimdall/api/alerts")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AlertsResource {

    private final AlertService alerts;
    private final AlertNotifier notifier;

    public record RuleView(String key, String description, String unit, boolean enabled, double threshold, long forMs) {}

    @GET
    public Map<String, Object> alerts() {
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

    @DELETE
    @Path("/history")
    public void clearHistory() {
        alerts.clearHistory();
    }
}
