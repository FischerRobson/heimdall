package com.fischer.heimdall.tracing;

import io.quarkus.runtime.configuration.MemorySize;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

@ApplicationScoped
public class TraceRegistry extends TraceStore {

    @Inject
    void configure(@ConfigProperty(name = "heimdall.traces.limit", defaultValue = "100") int limit,
                   @ConfigProperty(name = "heimdall.traces.max-size", defaultValue = "16M") MemorySize maxSize) {
        this.limit = limit;
        this.maxBytes = maxSize.asLongValue();
    }
}
