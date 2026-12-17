package com.fischer.heimdall.jvm;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.LinkedHashMap;
import java.util.Map;

/** Which JVM the dashboard shows, and whether it can be reached. */
@Path("/heimdall/api/source")
@Produces(MediaType.APPLICATION_JSON)
public class SourceResource {

    @Inject
    JvmSource source;

    @GET
    public Map<String, Object> source() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("local", source.local());
        view.put("name", source.name());
        boolean connected;
        String error = null;
        try {
            source.connection().getMBeanCount();
            connected = true;
        } catch (Exception e) {
            connected = false;
            error = e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage());
        }
        view.put("connected", connected);
        if (error != null) view.put("error", error);
        if (connected) {
            try {
                var runtime = source.runtime();
                view.put("vmName", runtime.getVmName());
                view.put("vmVersion", runtime.getVmVersion());
                view.put("pid", runtime.getPid());
                view.put("startTime", runtime.getStartTime());
                if (!source.local()) {
                    // the JVM runs Heimdall itself: its own dashboard shows everything
                    var name = new javax.management.ObjectName(Dashboard.NAME);
                    if (source.connection().isRegistered(name)) {
                        view.put("dashboardUrl", source.connection().getAttribute(name, "Url"));
                    }
                }
            } catch (Exception ignored) {
                // a remote JVM that went away between the two calls
            }
        }
        return view;
    }
}
