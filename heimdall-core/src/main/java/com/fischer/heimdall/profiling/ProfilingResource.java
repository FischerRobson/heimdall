package com.fischer.heimdall.profiling;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import io.quarkus.vertx.http.runtime.CurrentVertxRequest;
import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.DELETE;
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
import java.text.ParseException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Map;

@Path("/heimdall/api/profiling")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class ProfilingResource {
    private final ProfilingSession session;
    private final JfrRecorder recorder;
    private final HeimdallSettings settings;
    private final CurrentVertxRequest currentVertxRequest;

    @GET
    @Path("/status")
    public Response status() {
        if (!settings.isOn(Feature.JFR)) return off();
        return Response.ok(Map.of("sampling", session.status(), "recording", recorder.status())).build();
    }

    @POST
    @Path("/sampling/start")
    public Response startSampling() {
        if (!settings.isOn(Feature.JFR)) return off();
        try {
            session.start();
        } catch (UnsupportedOperationException e) {
            return Response.status(501).entity(Map.of("message", e.getMessage())).build();
        }
        return Response.ok(session.status()).build();
    }

    @POST
    @Path("/sampling/stop")
    public Response stopSampling() {
        if (!settings.isOn(Feature.JFR)) return off();
        session.stop();
        return Response.ok(session.status()).build();
    }

    @DELETE
    @Path("/sampling")
    public Response resetSampling() {
        if (!settings.isOn(Feature.JFR)) return off();
        session.reset();
        return Response.noContent().build();
    }

    @GET
    @Path("/flamegraph")
    public Response flameGraph() {
        if (!settings.isOn(Feature.JFR)) return off();
        return Response.ok(session.flameGraph()).build();
    }

    @GET
    @Path("/pinned")
    public Response pinned() {
        if (!settings.isOn(Feature.JFR)) return off();
        return Response.ok(session.pinned()).build();
    }

    @POST
    @Path("/recording/start")
    public Response startRecording(@QueryParam("seconds") @DefaultValue("60") long seconds) {
        if (!settings.isOn(Feature.JFR)) return off();
        try {
            return Response.ok(recorder.start(Duration.ofSeconds(seconds))).build();
        } catch (IllegalStateException e) {
            return Response.status(409).entity(Map.of("message", e.getMessage())).build();
        } catch (UnsupportedOperationException e) {
            return Response.status(501).entity(Map.of("message", e.getMessage())).build();
        } catch (IOException | ParseException e) {
            return Response.status(500).entity(Map.of("message", "could not start the recording")).build();
        }
    }

    @POST
    @Path("/recording/stop")
    public Response stopRecording() {
        if (!settings.isOn(Feature.JFR)) return off();
        return Response.ok(recorder.stop()).build();
    }

    @GET
    @Path("/recording/download")
    @Produces(MediaType.APPLICATION_OCTET_STREAM)
    public Response download() throws IOException {
        if (!settings.isOn(Feature.JFR)) return off();
        java.nio.file.Path file;
        try {
            file = recorder.dump();
        } catch (IllegalStateException e) {
            return Response.status(404).type(MediaType.APPLICATION_JSON).entity(Map.of("message", e.getMessage())).build();
        }
        file.toFile().deleteOnExit();
        file.getParent().toFile().deleteOnExit();
        RoutingContext request = currentVertxRequest.getCurrent();
        if (request != null) request.addEndHandler(ignored -> JfrRecorder.delete(file));

        long size = Files.size(file);
        StreamingOutput body = out -> {
            try {
                Files.copy(file, out);
            } finally {
                JfrRecorder.delete(file);
            }
        };
        String filename = "heimdall-" + ProcessHandle.current().pid() + "-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now()) + ".jfr";
        return Response.ok(body)
                .header("Content-Disposition", "attachment; filename=\"" + filename + "\"")
                .header("Content-Length", size)
                .build();
    }

    private static Response off() {
        return Response.status(403).type(MediaType.APPLICATION_JSON)
                .entity(Map.of("message", "turned off (heimdall.features." + Feature.JFR.key() + ")"))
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
