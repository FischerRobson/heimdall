package sample;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class SampleJob {
    @Scheduled(identity = "sample-job", every = "1h", delayed = "1h")
    void run() {
    }
}
