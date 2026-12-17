package com.fischer.heimdall.cache;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheManager;
import io.quarkus.cache.CaffeineCache;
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

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Path("/heimdall/api/cache")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class CacheResource {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final CacheManager cacheManager;
    private final HeimdallSettings settings;
    private final EventLog events;

    public record CacheView(String name, Long size) {}

    @GET
    public Response caches() {
        List<CacheView> caches = cacheManager.getCacheNames().stream()
                .sorted()
                .map(name -> new CacheView(name, cacheManager.getCache(name).map(CacheResource::size).orElse(null)))
                .toList();
        return Response.ok(Map.of("canInvalidate", settings.isOn(Feature.CACHE_CONTROL), "caches", caches)).build();
    }

    @DELETE
    @Path("/{name}")
    public Response invalidate(@PathParam("name") String name) {
        if (!settings.isOn(Feature.CACHE_CONTROL)) return off();
        Optional<Cache> cache = cacheManager.getCache(name);
        if (cache.isEmpty()) {
            return Response.status(404).entity(Map.of("message", "no cache " + name)).build();
        }
        cache.get().invalidateAll().await().atMost(TIMEOUT);
        events.record("cache", "cache " + name + " invalidated");
        return Response.noContent().build();
    }

    @DELETE
    public Response invalidateAll() {
        if (!settings.isOn(Feature.CACHE_CONTROL)) return off();
        for (String name : cacheManager.getCacheNames()) {
            cacheManager.getCache(name).ifPresent(c -> c.invalidateAll().await().atMost(TIMEOUT));
        }
        events.record("cache", "all caches invalidated");
        return Response.noContent().build();
    }

    private static Long size(Cache cache) {
        try {
            return (long) cache.as(CaffeineCache.class).keySet().size();
        } catch (IllegalStateException e) {
            return null;
        }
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
