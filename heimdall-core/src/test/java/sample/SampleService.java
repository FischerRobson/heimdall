package sample;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import com.fischer.heimdall.tracing.Heimdall;
import com.fischer.heimdall.tracing.HeimdallMonitor;

/**
 * Stand-in for a host-application service. Lives outside Heimdall's own packages
 * because the interceptor deliberately skips classes in "com.fischer.heimdall.".
 */
@ApplicationScoped
@HeimdallMonitor
public class SampleService {

    public String greet(String name, String password) {
        return "hello " + name;
    }

    public void fail() {
        throw new IllegalStateException("boom");
    }

    /** A lookup that misses: the caller's mistake (404), not a failure of the method. */
    public String find(long id) {
        if (id == 0) throw new jakarta.ws.rs.NotFoundException("item " + id);
        return "item " + id;
    }

    public void failWithError() {
        throw new AssertionError();
    }

    /** Reactive: the work only happens after subscription, on another thread. */
    public Uni<String> slowUni(long millis) {
        return Uni.createFrom().item("done").onItem().delayIt().by(Duration.ofMillis(millis));
    }

    public Uni<String> failingUni() {
        return Uni.createFrom().failure(new IllegalStateException("async boom"));
    }

    public CompletionStage<String> failingStage() {
        return CompletableFuture.supplyAsync(() -> {
            throw new IllegalStateException("stage boom");
        });
    }

    public Multi<Integer> numbers() {
        return Multi.createFrom().items(1, 2, 3);
    }

    /** Adds custom tags to the current span through the public Heimdall API. */
    public void tagged(String user) {
        Heimdall.tag("user", user);
        Heimdall.tag("attempt", 1);
        Heimdall.tag("missing", null);
        Heimdall.tag(" ", "ignored");   // blank keys are dropped
    }
}
