package com.fischer.heimdall.runtime;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import io.quarkus.scheduler.Scheduler;
import io.quarkus.scheduler.Trigger;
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

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

@Path("/heimdall/api/scheduler")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class SchedulerResource {
    private static final String OWN = "com.fischer.heimdall.";

    private final Scheduler scheduler;
    private final HeimdallSettings settings;
    private final EventLog events;

    public record Job(String id, String method, Instant previousFireTime, Instant nextFireTime,
                      boolean overdue, boolean paused) {}

    @GET
    @Path("/jobs")
    public Response jobs() {
        List<Job> jobs = scheduler.getScheduledJobs().stream()
                .filter(t -> !isOwn(t))
                .map(this::toJob)
                .sorted(Comparator.comparing(Job::method, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
        return Response.ok(Map.of(
                "running", scheduler.isRunning(),
                "canControl", settings.isOn(Feature.SCHEDULER_CONTROL),
                "jobs", jobs)).build();
    }

    @POST
    @Path("/jobs/{id}/pause")
    public Response pause(@PathParam("id") String id) {
        return control(id, true);
    }

    @POST
    @Path("/jobs/{id}/resume")
    public Response resume(@PathParam("id") String id) {
        return control(id, false);
    }

    private Response control(String id, boolean pause) {
        if (!settings.isOn(Feature.SCHEDULER_CONTROL)) return LoggersResource.off(Feature.SCHEDULER_CONTROL);
        Trigger trigger = scheduler.getScheduledJob(id);
        if (trigger == null || isOwn(trigger)) {
            return Response.status(404).entity(Map.of("message", "no job " + id)).build();
        }
        if (pause) scheduler.pause(id);
        else scheduler.resume(id);
        events.record("scheduler", "job " + trigger.getMethodDescription() + (pause ? " paused" : " resumed"));
        return Response.ok(toJob(trigger)).build();
    }

    private Job toJob(Trigger t) {
        return new Job(t.getId(), t.getMethodDescription(), t.getPreviousFireTime(), t.getNextFireTime(),
                t.isOverdue(), scheduler.isPaused(t.getId()));
    }

    private static boolean isOwn(Trigger trigger) {
        String method = trigger.getMethodDescription();
        return method != null && method.startsWith(OWN);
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
