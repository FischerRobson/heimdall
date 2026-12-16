package sample;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.concurrent.atomic.AtomicInteger;

/** Stand-in for an application bean with a cache. */
@ApplicationScoped
public class PriceService {

    private final AtomicInteger computations = new AtomicInteger();

    // a method, not a field: a field read through the CDI proxy sees the proxy's own copy
    public int computations() {
        return computations.get();
    }

    @CacheResult(cacheName = "prices")
    public double price(String sku) {
        computations.incrementAndGet();
        return sku.length() * 10.0;
    }
}
