package com.fischer.heimdall.kubernetes;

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

@Path("/heimdall/api/kubernetes")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class KubernetesResource {
    private final KubernetesService kubernetes;

    private final KubernetesSettings settings;

    @GET
    @Path("/pods")
    public Response pods() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("selector", settings.selector().orElse(null));
        try {
            view.put("namespace", kubernetes.namespace());
            view.put("pods", kubernetes.podViews());
            view.put("available", true);
        } catch (RuntimeException e) {
            view.put("available", false);
            view.put("error", e.getClass().getSimpleName() + (e.getMessage() == null ? "" : ": " + e.getMessage()));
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
