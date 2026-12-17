package com.fischer.heimdall.hub;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

@Path("/heimdall/api/hub")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class HubResource {
    private final HubService hub;

    @GET
    public Map<String, Object> hub() {
        List<InstanceSummary> instances = hub.summaries();
        return Map.of("enabled", !instances.isEmpty(), "instances", instances);
    }
}
