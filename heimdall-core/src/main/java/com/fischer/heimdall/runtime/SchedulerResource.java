package com.fischer.heimdall.runtime;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.Map;

@Path("/heimdall/api/scheduler")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class SchedulerResource {
    private final SchedulerService scheduler;
    private final HeimdallSettings settings;

    @GET
    @Path("/jobs")
    public Response jobs() {
        return Response.ok(Map.of(
                "running", scheduler.isRunning(),
                "canControl", settings.isOn(Feature.SCHEDULER_CONTROL),
                "jobs", scheduler.jobs())).build();
    }

    @POST
    @Path("/jobs/{id}/pause")
    public Response pause(@PathParam("id") String id) {
        if (!settings.isOn(Feature.SCHEDULER_CONTROL)) return LoggersResource.off(Feature.SCHEDULER_CONTROL);
        return Response.ok(scheduler.pause(id)).build();
    }

    @POST
    @Path("/jobs/{id}/resume")
    public Response resume(@PathParam("id") String id) {
        if (!settings.isOn(Feature.SCHEDULER_CONTROL)) return LoggersResource.off(Feature.SCHEDULER_CONTROL);
        return Response.ok(scheduler.resume(id)).build();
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
