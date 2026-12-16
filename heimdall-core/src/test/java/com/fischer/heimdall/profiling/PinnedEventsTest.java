package com.fischer.heimdall.profiling;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledForJreRange;
import org.junit.jupiter.api.condition.JRE;

import static org.junit.jupiter.api.Assertions.*;

class PinnedEventsTest {

    private static final Object LOCK = new Object();

    // from JDK 24 on (JEP 491) synchronized no longer pins a virtual thread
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
            assertTrue(event.durationMs() >= 20, "duration " + event.durationMs());
            assertTrue(event.stackTrace().stream().anyMatch(f -> f.contains("PinnedEventsTest")), event.stackTrace().toString());
        } finally {
            session.stop();
        }
    }
}
