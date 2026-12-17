package com.fischer.heimdall.appmetrics;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.List;

@Path("/heimdall/api/app-metrics")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AppMetricsResource {
    private final AppMetricsService metrics;

    @GET
    public Response list() {
        return Response.ok(metrics.list()).build();
    }

    @GET
    @Path("/value")
    public Response value(@QueryParam("name") String name, @QueryParam("tag") List<String> tagParams) {
        return Response.ok(metrics.values(name, tagParams)).build();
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
