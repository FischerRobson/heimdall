package com.fischer.heimdall.cache;

import com.fischer.heimdall.events.EventLog;
import io.quarkus.cache.Cache;
import io.quarkus.cache.CacheManager;
import io.quarkus.cache.CaffeineCache;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;

import java.time.Duration;
import java.util.List;

@ApplicationScoped
@RequiredArgsConstructor
public class CacheService {
    private static final Duration TIMEOUT = Duration.ofSeconds(10);

    private final CacheManager cacheManager;
    private final EventLog events;

    public List<CacheView> caches() {
        return cacheManager.getCacheNames().stream()
                .sorted()
                .map(name -> new CacheView(name, cacheManager.getCache(name).map(CacheService::size).orElse(null)))
                .toList();
    }

    public void invalidate(String name) {
        Cache cache = cacheManager.getCache(name).orElseThrow(NotFoundException::new);
        cache.invalidateAll().await().atMost(TIMEOUT);
        events.record("cache", "cache " + name + " invalidated");
    }

    public void invalidateAll() {
        for (String name : cacheManager.getCacheNames()) {
            cacheManager.getCache(name).ifPresent(c -> c.invalidateAll().await().atMost(TIMEOUT));
        }
        events.record("cache", "all caches invalidated");
    }

    private static Long size(Cache cache) {
        try {
            return (long) cache.as(CaffeineCache.class).keySet().size();
        } catch (IllegalStateException e) {
            return null;
        }
    }
}
