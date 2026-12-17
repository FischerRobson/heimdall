package com.fischer.heimdall.hub;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.Map;

/** The instances this Heimdall watches, side by side (empty when it watches none). */
@Path("/heimdall/api/hub")
@Produces(MediaType.APPLICATION_JSON)
public class HubResource {

    @Inject
    HubService hub;

    @GET
    public Map<String, Object> hub() {
        List<InstanceSummary> instances = hub.summaries();
        return Map.of("enabled", !instances.isEmpty(), "instances", instances);
    }
}
