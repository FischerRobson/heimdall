package com.fischer.heimdall.appchecks;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.LinkedHashMap;
import java.util.Map;

/** The application's health checks, for the dashboard. */
@Path("/heimdall/api/checks")
@Produces(MediaType.APPLICATION_JSON)
public class ChecksResource {

    @Inject
    HealthMonitor monitor;

    /** @param refresh read every check now instead of the last round's result */
    @GET
    public Map<String, Object> health(@QueryParam("refresh") boolean refresh) {
        if (refresh || monitor.readAt() == 0) monitor.refresh();
        Map<String, Object> view = new LinkedHashMap<>();
        var checks = monitor.checks();
        view.put("status", checks.stream().allMatch(c -> "UP".equals(c.status())) ? "UP" : "DOWN");
        view.put("readAt", monitor.readAt());
        view.put("checks", checks);
        view.put("history", monitor.history());
        return view;
    }
}
