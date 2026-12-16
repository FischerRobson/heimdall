package com.fischer.heimdall.metrics;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.exceptions.ErrorResponse;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import com.fischer.heimdall.history.MetricsHistory;
import io.quarkus.vertx.http.runtime.CurrentVertxRequest;
import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.StreamingOutput;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;
import com.fischer.heimdall.tracing.HeimdallMonitor;

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Path("/heimdall/api/metrics")
@RequiredArgsConstructor
@HeimdallMonitor
public class MetricsResource {

    private final MetricsService metricsService;
    private final MetricsHistory metricsHistory;
    private final HeapDumpService heapDumpService;
    private final CurrentVertxRequest currentVertxRequest;
    private final HeimdallSettings settings;
    private final GcEventListener gcEvents;

    @GET
    @Produces(MediaType.APPLICATION_JSON)
    public Response getMetrics() {
        return Response.ok(metricsService.getMetrics()).build();
    }

    @GET
    @Path("/history")
    @Produces(MediaType.APPLICATION_JSON)
    public Response getMetricsHistory(@QueryParam("range") @DefaultValue("3m") String range) {
        // 3m: every snapshot (heimdall.history.limit); 1h: one aggregate per minute
        // (heimdall.history.long-limit)
        if (range.equals("1h")) {
            return Response.ok(metricsHistory.getPerMinute()).build();
        }
        return Response.ok(metricsHistory.getAll()).build();
    }

    /** The last garbage collections (up to 200), most recent first. */
    @GET
    @Path("/gc/events")
    @Produces(MediaType.APPLICATION_JSON)
    public Response gcEvents() {
        return Response.ok(gcEvents.recent()).build();
    }

    @POST
    @Path("/gc")
    @Produces(MediaType.APPLICATION_JSON)
    public Response triggerGc() {
        return Response.ok(metricsService.triggerGarbageCollection()).build();
    }

    /**
     * Downloads a heap dump (.hprof). GET so a plain link can stream it straight to disk —
     * heap dumps can be gigabytes, too big to buffer in the browser.
     * Pauses the JVM while it is written; meant for dev/staging, not production.
     */
    @GET
    @Path("/heapdump")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    public Response heapDump(@QueryParam("live") @DefaultValue("true") boolean live) throws IOException {
        if (!settings.isOn(Feature.HEAP_DUMP)) {
            return error(Response.Status.FORBIDDEN,
                    new IllegalStateException("heap dumps are turned off (heimdall.features.heap-dump)"));
        }
        java.nio.file.Path file;
        try {
            file = heapDumpService.dump(live);
        } catch (IllegalStateException e) {
            return error(Response.Status.CONFLICT, e);
        } catch (UnsupportedOperationException e) {
            return error(Response.Status.NOT_IMPLEMENTED, e);
        }

        // the stream deletes the file when it is done; when the client goes away before
        // the stream even starts, the end of the request does it. Exit is a last resort.
        file.getParent().toFile().deleteOnExit();
        file.toFile().deleteOnExit();
        RoutingContext request = currentVertxRequest.getCurrent();
        if (request != null) {
            request.addEndHandler(ignored -> HeapDumpService.delete(file));
        }

        long size = Files.size(file);
        StreamingOutput body = out -> {
            try {
                Files.copy(file, out);
            } finally {
                HeapDumpService.delete(file);
            }
        };

        String filename = "heimdall-heap-" + ProcessHandle.current().pid() + "-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now()) + ".hprof";

        return Response.ok(body)
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .header("Content-Length", size)
                .build();
    }

    private Response error(Response.Status status, RuntimeException e) {
        return Response.status(status)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorResponse(status, e.getMessage(), e.getClass().getSimpleName()))
                .build();
    }

    // scoped to this resource only — a global @Provider ExceptionMapper would also
    // intercept exceptions thrown by the host application's own endpoints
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
