package com.fischer.heimdall.cache;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.Map;

@Path("/heimdall/api/cache")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class CacheResource {
    private final CacheService caches;
    private final HeimdallSettings settings;

    @GET
    public Response caches() {
        return Response.ok(Map.of("canInvalidate", settings.isOn(Feature.CACHE_CONTROL), "caches", caches.caches())).build();
    }

    @DELETE
    @Path("/{name}")
    public Response invalidate(@PathParam("name") String name) {
        if (!settings.isOn(Feature.CACHE_CONTROL)) return off();
        caches.invalidate(name);
        return Response.noContent().build();
    }

    @DELETE
    public Response invalidateAll() {
        if (!settings.isOn(Feature.CACHE_CONTROL)) return off();
        caches.invalidateAll();
        return Response.noContent().build();
    }

    private static Response off() {
        return Response.status(403)
                .entity(Map.of("message", "turned off (heimdall.features." + Feature.CACHE_CONTROL.key() + ")"))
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
