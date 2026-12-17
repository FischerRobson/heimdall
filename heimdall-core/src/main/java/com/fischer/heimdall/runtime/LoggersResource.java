package com.fischer.heimdall.runtime;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.Map;

@Path("/heimdall/api/logs")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class LoggersResource {
    private final LogCapture logCapture;
    private final HeimdallSettings settings;
    private final LoggersService loggers;

    @GET
    @Path("/recent")
    public Response recent() {
        if (!settings.isOn(Feature.LOGS)) return off(Feature.LOGS);
        return Response.ok(logCapture.recent()).build();
    }

    @GET
    @Path("/loggers")
    public Response loggers() {
        if (!settings.isOn(Feature.LOGS)) return off(Feature.LOGS);
        return Response.ok(Map.of("canChange", settings.isOn(Feature.LOG_LEVELS), "loggers", loggers.loggers())).build();
    }

    @PUT
    @Path("/loggers/{name}")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response setLevel(@PathParam("name") String name, LevelRequest request) {
        if (!settings.isOn(Feature.LOG_LEVELS)) return off(Feature.LOG_LEVELS);
        return Response.ok(loggers.setLevel(name, request == null ? null : request.getLevel())).build();
    }

    @DELETE
    @Path("/loggers/{name}")
    public Response reset(@PathParam("name") String name) {
        if (!settings.isOn(Feature.LOG_LEVELS)) return off(Feature.LOG_LEVELS);
        return Response.ok(loggers.reset(name)).build();
    }

    static Response off(Feature feature) {
        return Response.status(403)
                .entity(Map.of("message", "turned off (heimdall.features." + feature.key() + ")"))
                .build();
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
