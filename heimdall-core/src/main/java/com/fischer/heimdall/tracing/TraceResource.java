package com.fischer.heimdall.tracing;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Path("/heimdall/api/traces")
@RequiredArgsConstructor
public class TraceResource {
    @ConfigProperty(name = "heimdall.tracing.sample-rate", defaultValue = "1.0")
    double sampleRate;

    @ConfigProperty(name = "heimdall.tracing.otel-link")
    Optional<String> otelLink;

    private final TraceRegistry traceRegistry;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getTraces() {
        return Response.ok(traceRegistry.getAll()).build();
    }

    @GET
    @Path("/settings")
    @Produces(MediaType.APPLICATION_JSON)
    public Response settings() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("sampleRate", sampleRate);

        view.put("otelLink", otelLink.orElse(null));
        view.put("openTelemetry", OtelBridge.present());
        view.put("bytes", traceRegistry.bytes());
        return Response.ok(view).build();
    }

    @GET
    @Path("/errors")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getErrors() {
        return Response.ok(traceRegistry.getErrors()).build();
    }

    @GET
    @Path("/method/{method}")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getByMethod(@PathParam("method") String method) {
        return Response.ok(traceRegistry.getByMethod(method)).build();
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