package com.fischer.heimdall.appchecks;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.LinkedHashMap;
import java.util.Map;

@Path("/heimdall/api/checks")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class ChecksResource {
    private final HealthMonitor monitor;

    @GET
    public Map<String, Object> health(@QueryParam("refresh") boolean refresh) {
        if (refresh || monitor.readAt() == 0) monitor.refresh();
        Map<String, Object> view = new LinkedHashMap<>();
        var checks = monitor.checks();
        view.put("status", checks.stream().allMatch(c -> "UP".equals(c.getStatus())) ? "UP" : "DOWN");
        view.put("readAt", monitor.readAt());
        view.put("checks", checks);
        view.put("history", monitor.history());
        return view;
    }
}
