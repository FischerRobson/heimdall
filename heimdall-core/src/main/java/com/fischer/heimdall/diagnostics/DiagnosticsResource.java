package com.fischer.heimdall.diagnostics;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.exceptions.ExceptionMappers;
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

import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Path("/heimdall/api/diagnostics")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class DiagnosticsResource {
    private final DiagnosticsService diagnostics;
    private final HeimdallSettings settings;
    private final CurrentVertxRequest currentVertxRequest;

    @POST
    @Path("/histogram")
    public Response histogram(@QueryParam("live") @DefaultValue("false") boolean live,
                              @QueryParam("top") @DefaultValue("200") int top) {
        if (!settings.isOn(Feature.HEAP_HISTOGRAM)) return off(Feature.HEAP_HISTOGRAM);
        if (!diagnostics.available()) return unsupported();
        try {
            return Response.ok(diagnostics.classHistogram(live, top)).build();
        } catch (IllegalStateException e) {
            return Response.status(409).entity(Map.of("message", e.getMessage())).build();
        } catch (UnsupportedOperationException e) {
            return unsupported();
        }
    }

    @GET
    @Path("/vm")
    public Response vm() {
        return Response.ok(diagnostics.vmInfo(settings.isOn(Feature.CONFIG))).build();
    }

    @GET
    @Path("/native-memory")
    public Response nativeMemory() {
        return Response.ok(diagnostics.nativeMemory()).build();
    }

    @POST
    @Path("/virtual-threads")
    public Response virtualThreads() throws IOException {
        try {
            return Response.ok(diagnostics.virtualThreads()).build();
        } catch (UnsupportedOperationException e) {
            return unsupported();
        }
    }

    @POST
    @Path("/virtual-threads/download")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    public Response downloadThreads() throws IOException {
        java.nio.file.Path file;
        try {
            file = diagnostics.dumpThreads();
        } catch (UnsupportedOperationException e) {
            return unsupported();
        }
        file.toFile().deleteOnExit();
        file.getParent().toFile().deleteOnExit();
        RoutingContext request = currentVertxRequest.getCurrent();
        if (request != null) request.addEndHandler(ignored -> DiagnosticsService.deleteDump(file));
        long size = Files.size(file);
        StreamingOutput body = out -> {
            try {
                Files.copy(file, out);
            } finally {
                DiagnosticsService.deleteDump(file);
            }
        };
        String filename = "heimdall-threads-" + ProcessHandle.current().pid() + "-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now()) + ".json";
        return Response.ok(body)
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .header("Content-Length", size)
                .build();
    }

    private static Response off(Feature feature) {
        return Response.status(403).type(MediaType.APPLICATION_JSON)
                .entity(Map.of("message", "turned off (heimdall.features." + feature.key() + ")")).build();
    }

    private static Response unsupported() {
        return Response.status(501).type(MediaType.APPLICATION_JSON)
                .entity(Map.of("message", "not supported on this JVM")).build();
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
