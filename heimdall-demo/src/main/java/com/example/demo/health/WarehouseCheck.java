package com.example.demo.health;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

/**
 * A pretend upstream for heimdall-health: with the load generator on it is DOWN for 20
 * seconds of every 2 minutes, so the health page, the chart marker and the health-down
 * alert have something to show.
 */
@Readiness
@ApplicationScoped
public class WarehouseCheck implements HealthCheck {

    @ConfigProperty(name = "demo.load.enabled", defaultValue = "false")
    boolean flaky;

    @Override
    public HealthCheckResponse call() {
        boolean down = flaky && System.currentTimeMillis() % 120_000 < 20_000;
        return HealthCheckResponse.named("warehouse")
                .status(!down)
                .withData("url", "http://warehouse.internal:8080")
                .withData("pending", down ? 42 : 0)
                .build();
    }
}
