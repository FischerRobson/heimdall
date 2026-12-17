package com.fischer.heimdall.appchecks;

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

import java.util.LinkedHashMap;
import java.util.Map;

@Path("/heimdall/api/checks")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class ChecksResource {
    private final HealthMonitor monitor;

    @GET
    public Response health(@QueryParam("refresh") boolean refresh) {
        if (refresh || monitor.readAt() == 0) monitor.refresh();
        Map<String, Object> view = new LinkedHashMap<>();
        var checks = monitor.checks();
        view.put("status", checks.stream().allMatch(c -> "UP".equals(c.getStatus())) ? "UP" : "DOWN");
        view.put("readAt", monitor.readAt());
        view.put("checks", checks);
        view.put("history", monitor.history());
        return Response.ok(view).build();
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
