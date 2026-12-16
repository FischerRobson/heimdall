package com.fischer.heimdall.profiling;

import io.quarkus.runtime.ShutdownEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jdk.jfr.Configuration;
import jdk.jfr.Recording;
import jdk.jfr.RecordingState;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.ParseException;
import java.time.Duration;
import java.time.Instant;

/**
 * One JFR recording at a time, with the JDK's "profile" settings, for download and
 * analysis in JDK Mission Control. It stops by itself after its duration; the file
 * is written to an owner-only temporary directory and deleted once downloaded.
 */
@ApplicationScoped
public class JfrRecorder {

    static final Duration MAX_DURATION = Duration.ofMinutes(10);

    // events whose fields carry the environment, system properties and JVM arguments —
    // where secrets usually live (-Dheimdall.auth.token=..., DB_PASSWORD=...). A .jfr
    // file leaves the server, so they are left out of it.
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

    /**
     * Writes the recording (stopping it first) to a private temporary file; the caller
     * streams and deletes it. The recording is discarded afterwards.
     */
    public synchronized Path dump() throws IOException {
        if (recording == null) throw new IllegalStateException("no recording to download");
        if (recording.getState() == RecordingState.RUNNING) recording.stop();
        Path dir = Files.createTempDirectory("heimdall-jfr-");   // owner-only on POSIX
        Path file = dir.resolve("recording.jfr");
        recording.dump(file);
        discard();
        return file;
    }

    public static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
            Path dir = file.getParent();
            if (dir != null && dir.getFileName().toString().startsWith("heimdall-jfr-")) {
                Files.deleteIfExists(dir);
            }
        } catch (IOException ignored) {
            // best effort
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
