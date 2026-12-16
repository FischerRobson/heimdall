package com.fischer.heimdall.tracing;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.List;

@Path("/heimdall/api/traces")
@RequiredArgsConstructor
public class TraceResource {

    private final TraceRegistry traceRegistry;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public List<HeimdallTrace> getTraces() {
        return traceRegistry.getAll();
    }

    /** How traces are kept and where to open them in the tracing backend. */
    @GET
    @Path("/settings")
    @Produces(MediaType.APPLICATION_JSON)
    public java.util.Map<String, Object> settings() {
        var config = org.eclipse.microprofile.config.ConfigProvider.getConfig();
        java.util.Map<String, Object> view = new java.util.LinkedHashMap<>();
        view.put("sampleRate", config.getOptionalValue("heimdall.tracing.sample-rate", Double.class).orElse(1.0));
        // e.g. https://jaeger.example/trace/{traceId}
        view.put("otelLink", config.getOptionalValue("heimdall.tracing.otel-link", String.class).orElse(null));
        view.put("openTelemetry", OtelBridge.present());
        view.put("bytes", traceRegistry.bytes());
        return view;
    }

    @GET
    @Path("/errors")
    @Produces(MediaType.APPLICATION_JSON)
    public List<HeimdallTrace> getErrors() {
        return traceRegistry.getErrors();
    }

    @GET
    @Path("/method/{method}")
    @Produces(MediaType.APPLICATION_JSON)
    public List<HeimdallTrace> getByMethod(@PathParam("method") String method) {
        return traceRegistry.getByMethod(method);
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