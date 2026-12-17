package com.fischer.heimdall.alerts;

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

@Path("/heimdall/api/alerts")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AlertsResource {
    private final AlertService alerts;
    private final AlertsView view;

    @GET
    public Response alerts() {
        return Response.ok(view.snapshot()).build();
    }

    @DELETE
    @Path("/history")
    public void clearHistory() {
        alerts.clearHistory();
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
