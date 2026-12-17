package sample;

import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import com.fischer.heimdall.tracing.Heimdall;
import com.fischer.heimdall.tracing.HeimdallMonitor;

@ApplicationScoped
@HeimdallMonitor
public class SampleService {
    public String greet(String name, String password) {
        return "hello " + name;
    }

    public void fail() {
        throw new IllegalStateException("boom");
    }

    public String find(long id) {
        if (id == 0) throw new jakarta.ws.rs.NotFoundException("item " + id);
        return "item " + id;
    }

    public void failWithError() {
        throw new AssertionError();
    }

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

    public void tagged(String user) {
        Heimdall.tag("user", user);
        Heimdall.tag("attempt", 1);
        Heimdall.tag("missing", null);
        Heimdall.tag(" ", "ignored");
    }
}
