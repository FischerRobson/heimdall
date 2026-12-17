package com.fischer.heimdall.beans;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class MethodStatsRegistry extends MethodStatsTable {

    @Inject
    public void configure(@ConfigProperty(name = "heimdall.monitor.slow-threshold", defaultValue = "500") long slowThresholdMs,
                   @ConfigProperty(name = "heimdall.monitor.error-rate-threshold", defaultValue = "5") double errorRateThresholdPct) {
        this.slowThresholdMs = slowThresholdMs;
        this.errorRateThresholdPct = errorRateThresholdPct;
    }
}
