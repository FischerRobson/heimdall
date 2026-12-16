package com.fischer.heimdall.connections;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import com.fischer.heimdall.tracing.HeimdallMonitor;

@Path("/heimdall/api/connections")
@RequiredArgsConstructor
@HeimdallMonitor
public class ConnectionsResource {

    private final ConnectionsService connectionsService;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getConnections() {
        return Response.ok(connectionsService.detectConnections()).build();
    }

    // scoped to this resource only — see MetricsResource for rationale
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
