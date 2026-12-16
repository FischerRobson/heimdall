package com.fischer.heimdall.profiling;

import jdk.jfr.consumer.RecordingFile;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.time.Duration;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

class JfrSecretsTest {

    @Test
    void recordingLeavesOutEnvironmentPropertiesAndJvmArguments() throws Exception {
        JfrRecorder recorder = new JfrRecorder();
        recorder.start(Duration.ofSeconds(30));
        Thread.sleep(500);
        Path file = recorder.dump();
        try {
            Set<String> types = RecordingFile.readAllEvents(file).stream()
                    .map(e -> e.getEventType().getName())
                    .collect(Collectors.toSet());
            assertFalse(types.isEmpty());
            for (String secret : JfrRecorder.SECRET_EVENTS) {
                assertFalse(types.contains(secret), secret + " must not be recorded");
            }
        } finally {
            JfrRecorder.delete(file);
        }
    }
}
