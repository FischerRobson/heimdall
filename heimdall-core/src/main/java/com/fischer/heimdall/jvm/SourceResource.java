package com.fischer.heimdall.jvm;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import javax.management.ObjectName;

@Path("/heimdall/api/source")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class SourceResource {
    private final JvmSource source;

    @GET
    public Response source() {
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
                    var name = new ObjectName(Dashboard.NAME);
                    if (source.connection().isRegistered(name)) {
                        view.put("dashboardUrl", source.connection().getAttribute(name, "Url"));
                    }
                }
            } catch (Exception ignored) {
            }
        }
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
