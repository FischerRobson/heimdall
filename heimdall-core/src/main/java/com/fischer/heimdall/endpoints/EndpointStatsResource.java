package com.fischer.heimdall.endpoints;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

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

    @ServerExceptionMapper
    public Response mapIllegalArgument(IllegalArgumentException e) {
        return ExceptionMappers.badRequest(e);
    }

    @ServerExceptionMapper
    public Response mapNotFound(NotFoundException e) {
        return ExceptionMappers.notFound();
    }

    @ServerExceptionMapper
    public Response mapNullPointer(NullPointerException e) {
        return ExceptionMappers.nullPointer(e);
    }

    @ServerExceptionMapper
    public Response mapException(Exception e) {
        return ExceptionMappers.internalError(e);
    }
}
