package com.fischer.heimdall.alerts;

import com.fischer.heimdall.metrics.MetricsService;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestProfile(AlertsApiTest.LowHeapThreshold.class)
class AlertsApiTest {

    public static class LowHeapThreshold implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "heimdall.alert.heap.threshold", "0.001",
                    "heimdall.alert.heap.for", "0s",
                    "heimdall.alert.cpu.enabled", "false");
        }
    }

    @Inject
    AlertService alerts;

    @Inject
    MetricsService metrics;

    @Test
    void aRuleAboveItsThresholdFiresAndLeavesAMarker() {
        alerts.evaluate(metrics.getMetrics());

        given().get("/heimdall/api/alerts").then().statusCode(200)
                .body("enabled", is(true))
                .body("webhook", is(false))
                .body("active.find { it.rule == 'heap' }.status", is("firing"))
                .body("active.find { it.rule == 'heap' }.threshold", is(0.001f))
                .body("rules.find { it.key == 'cpu' }.enabled", is(false))
                .body("rules.find { it.key == 'endpoint-p95' }.threshold", is(1000f))
                .body("rules.find { it.key == 'endpoint-p95' }.forMs", is(120000));
        given().get("/heimdall/api/events").then().statusCode(200)
                .body("findAll { it.type == 'alert' }.message", hasItem(startsWith("alert: heap used is")));
    }
}
