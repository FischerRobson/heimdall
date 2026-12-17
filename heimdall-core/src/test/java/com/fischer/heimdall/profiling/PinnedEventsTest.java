package com.fischer.heimdall.profiling;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledForJreRange;
import org.junit.jupiter.api.condition.JRE;

import static org.junit.jupiter.api.Assertions.*;

class PinnedEventsTest {
    private static final Object LOCK = new Object();

    @Test
    @EnabledForJreRange(max = JRE.JAVA_23)
    void sleepingInsideSynchronizedOnAVirtualThreadIsReported() throws Exception {
        ProfilingSession session = new ProfilingSession();
        session.start();
        try {
            Thread vt = Thread.ofVirtual().name("pinned-vt").start(() -> {
                synchronized (LOCK) {
                    try {
                        Thread.sleep(100);
                    } catch (InterruptedException e) {
                        Thread.currentThread().interrupt();
                    }
                }
            });
            vt.join();
            Poll.until(10_000, () -> !session.pinned().isEmpty());
            PinnedEvent event = session.pinned().get(0);
            assertTrue(event.getDurationMs() >= 20, "duration " + event.getDurationMs());
            assertTrue(event.getStackTrace().stream().anyMatch(f -> f.contains("PinnedEventsTest")), event.getStackTrace().toString());
        } finally {
            session.stop();
        }
    }
}
