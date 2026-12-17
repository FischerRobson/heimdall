package com.fischer.heimdall.profiling;

import com.fischer.heimdall.download.FileDownload;
import io.quarkus.runtime.ShutdownEvent;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.ws.rs.core.StreamingOutput;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import jdk.jfr.RecordingState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@ApplicationScoped
public class JfrRecorder {
    static final Duration MAX_DURATION = Duration.ofMinutes(10);

    static final String[] SECRET_EVENTS = {
            "jdk.InitialEnvironmentVariable", "jdk.InitialSystemProperty", "jdk.JVMInformation"};
    private static final long MAX_SIZE = 200L * 1024 * 1024;

    private Recording recording;
    private Instant startedAt;
    private Duration duration;

    public record Status(String state, Instant startedAt, Long durationSeconds) {}

    public synchronized Status status() {
        if (recording == null) return new Status("NONE", null, null);
        return new Status(recording.getState().name(), startedAt, duration.toSeconds());
    }

    public synchronized Status start(Duration requested) throws IOException, ParseException {
        if (!JfrSupport.available()) throw new UnsupportedOperationException("JFR is not available in this JVM");
        if (recording != null && recording.getState() == RecordingState.RUNNING) {
            throw new IllegalStateException("a recording is already running");
        }
        discard();
        Duration d = requested.isNegative() || requested.isZero() || requested.compareTo(MAX_DURATION) > 0
                ? MAX_DURATION : requested;
        Recording r = new Recording(Configuration.getConfiguration("profile"));
        r.setName("heimdall");
        for (String event : SECRET_EVENTS) r.disable(event);
        r.setToDisk(true);
        r.setMaxSize(MAX_SIZE);
        r.setDuration(d);
        r.start();
        recording = r;
        startedAt = Instant.now();
        duration = d;
        return status();
    }

    public synchronized Status stop() {
        if (recording != null && recording.getState() == RecordingState.RUNNING) {
            recording.stop();
        }
        return status();
    }

    public synchronized Path dump() throws IOException {
        if (recording == null) throw new IllegalStateException("no recording to download");
        if (recording.getState() == RecordingState.RUNNING) recording.stop();
        Path dir = Files.createTempDirectory("heimdall-jfr-");
        Path file = dir.resolve("recording.jfr");
        recording.dump(file);
        discard();
        return file;
    }

    public FileDownload download(RoutingContext request) throws IOException {
        Path file = dump();
        file.toFile().deleteOnExit();
        file.getParent().toFile().deleteOnExit();
        if (request != null) request.addEndHandler(ignored -> delete(file));
        long size = Files.size(file);
        StreamingOutput body = out -> {
            try {
                Files.copy(file, out);
            } finally {
                delete(file);
            }
        };
        String filename = "heimdall-" + ProcessHandle.current().pid() + "-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now()) + ".jfr";
        return new FileDownload(filename, size, body);
    }

    public static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
            Path dir = file.getParent();
            if (dir != null && dir.getFileName().toString().startsWith("heimdall-jfr-")) {
                Files.deleteIfExists(dir);
            }
        } catch (IOException ignored) {
        }
    }

    void onStop(@Observes ShutdownEvent event) {
        discard();
    }

    private synchronized void discard() {
        if (recording != null) {
            recording.close();
            recording = null;
        }
    }
}
