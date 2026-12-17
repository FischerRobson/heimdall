package com.fischer.heimdall.config;

import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.security.Role;
import io.quarkus.vertx.http.runtime.CurrentVertxRequest;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

@Path("/heimdall/api/features")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class FeaturesResource {
    private final HeimdallSettings settings;
    private final CurrentVertxRequest request;
    private final JvmSource source;

    @GET
    public Map<String, Boolean> features() {
        Map<String, Boolean> features = new LinkedHashMap<>(settings.features());
        boolean admin = Role.of(request.getCurrent()) == Role.ADMIN;
        features.put("admin", admin);

        boolean agent = source.local();
        features.put("agent", agent);
        if (!agent) {
            for (Feature feature : new Feature[]{Feature.HEAP_DUMP, Feature.JFR, Feature.LOGS, Feature.LOG_LEVELS,
                    Feature.CONFIG, Feature.SCHEDULER_CONTROL, Feature.CACHE_CONTROL}) {
                features.put(feature.key(), false);
            }
        }
        if (!admin) {
            for (Feature feature : Feature.values()) {
                if (feature.action()) features.put(feature.key(), false);
            }
        }
        return features;
    }
}
