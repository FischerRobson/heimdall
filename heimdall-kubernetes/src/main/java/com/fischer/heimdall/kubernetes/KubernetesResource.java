package com.fischer.heimdall.kubernetes;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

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
    public Map<String, Object> pods() {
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
        return view;
    }
}
