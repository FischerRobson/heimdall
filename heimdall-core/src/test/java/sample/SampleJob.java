package sample;

import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;

/** Stand-in for an application's scheduled job. */
@ApplicationScoped
public class SampleJob {

    @Scheduled(identity = "sample-job", every = "1h", delayed = "1h")
    void run() {
    }
}
