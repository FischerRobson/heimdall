package com.fischer.heimdall.endpoints;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;

import java.util.List;
import java.util.Map;

@Path("/heimdall/api/endpoints")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class EndpointStatsResource {

    private final EndpointStatsRegistry registry;

    @GET
    @Path("/stats")
    public Map<String, List<EndpointStatsView>> stats() {
        return Map.of("endpoints", registry.snapshot());
    }

    @DELETE
    @Path("/stats")
    public Response reset() {
        registry.reset();
        return Response.noContent().build();
    }
}
