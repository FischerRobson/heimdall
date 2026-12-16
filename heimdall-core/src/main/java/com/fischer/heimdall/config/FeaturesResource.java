package com.fischer.heimdall.config;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.Map;

/**
 * Which features are on, so the dashboard can hide what the server would refuse
 * (e.g. the heap dump button in prod).
 */
@Path("/heimdall/api/features")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class FeaturesResource {

    private final HeimdallSettings settings;

    @GET
    public Map<String, Boolean> features() {
        return settings.features();
    }
}
