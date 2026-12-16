package com.example.demo.orders;

import com.fischer.heimdall.tracing.Heimdall;
import com.fischer.heimdall.tracing.HeimdallMonitor;
import io.micrometer.core.annotation.Timed;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.NotFoundException;

import java.util.List;

@ApplicationScoped
@HeimdallMonitor
public class OrderService {

    @Inject
    OrderRepository repository;

    // the demo's own meters, for the app metrics page
    @Inject
    MeterRegistry registry;

    public List<Order> list() {
        return repository.findAll();
    }

    public Order get(long id) {
        // business context on the current span — shows up in the trace's tags
        Heimdall.tag("orderId", id);
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Order " + id + " not found"));
    }

    public Order create(CreateOrderRequest request) {
        if (request == null || request.customer() == null || request.customer().isBlank()) {
            throw new IllegalArgumentException("customer is required");
        }
        Order order = repository.save(request.customer(), request.total());
        Heimdall.tag("orderId", order.id());
        registry.counter("demo.orders.created").increment();
        registry.summary("demo.orders.amount").record(request.total());
        return order;
    }

    /** Cached (quarkus-cache, via heimdall-cache): shows up on the runtime page's cache tab. */
    @io.quarkus.cache.CacheResult(cacheName = "order-summary")
    public java.util.Map<String, Object> summary(String customerPrefix) {
        List<Order> matching = repository.findAll().stream()
                .filter(o -> o.customer().startsWith(customerPrefix))
                .toList();
        return java.util.Map.of("prefix", customerPrefix, "orders", matching.size(),
                "total", matching.stream().mapToDouble(Order::total).sum());
    }

    /** Deliberately slow, to see a long span in the waterfall. */
    @Timed(value = "demo.orders.report", description = "Time to build the orders report")
    public List<Order> slowReport() {
        OrderRepository.simulateLatency(400, 900);
        List<Order> orders = repository.findAll();
        reconcile(orders);
        return orders;
    }

    /** Real CPU work (~50 ms), so the report shows up in the profiling page's flame graph. */
    long reconcile(List<Order> orders) {
        long hash = 17;
        long until = System.nanoTime() + 50_000_000L;
        while (System.nanoTime() < until) {
            for (Order order : orders) {
                hash = hash * 31 + Double.hashCode(Math.sqrt(order.total() * hash));
            }
        }
        return hash;
    }

    /** Deliberately failing, to see an error span. */
    public void fail() {
        throw new IllegalStateException("payment provider unavailable (simulated)");
    }
}
