package sample;

import io.quarkus.cache.CacheResult;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.concurrent.atomic.AtomicInteger;

@ApplicationScoped
public class PriceService {
    private final AtomicInteger computations = new AtomicInteger();

    public int computations() {
        return computations.get();
    }

    @CacheResult(cacheName = "prices")
    public double price(String sku) {
        computations.incrementAndGet();
        return sku.length() * 10.0;
    }
}
