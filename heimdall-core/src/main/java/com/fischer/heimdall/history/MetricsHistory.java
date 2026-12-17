package com.fischer.heimdall.history;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class MetricsHistory extends SnapshotHistory {

    @Inject
    public void configure(@ConfigProperty(name = "heimdall.history.limit", defaultValue = "60") int limit,
                   @ConfigProperty(name = "heimdall.history.long-limit", defaultValue = "60") int longLimit) {
        this.limit = limit;
        this.longLimit = longLimit;
    }
}
