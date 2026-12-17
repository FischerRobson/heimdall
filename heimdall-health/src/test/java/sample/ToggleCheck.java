package sample;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.health.HealthCheck;
import org.eclipse.microprofile.health.HealthCheckResponse;
import org.eclipse.microprofile.health.Readiness;

/** A readiness check the test turns DOWN and UP. */
@Readiness
@ApplicationScoped
public class ToggleCheck implements HealthCheck {

    public static volatile boolean up = true;

    @Override
    public HealthCheckResponse call() {
        return HealthCheckResponse.named("toggle")
                .status(up)
                .withData("url", "jdbc:postgresql://app:hunter2@db/app")
                .withData("password", "hunter2")
                .withData("retries", 3)
                .build();
    }
}
