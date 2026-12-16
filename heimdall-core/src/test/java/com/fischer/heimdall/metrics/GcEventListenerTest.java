package com.fischer.heimdall.metrics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class GcEventListenerTest {

    @Test
    void recordsCollectionsAnnouncedByTheJvm() throws InterruptedException {
        GcEventListener listener = new GcEventListener();
        listener.start();
        try {
            System.gc();
            List<GcEvent> events = List.of();
            // notifications arrive asynchronously, on the JVM's own thread
            for (int i = 0; i < 50 && events.isEmpty(); i++) {
                Thread.sleep(100);
                events = listener.recent();
            }
            assertFalse(events.isEmpty(), "no GC notification after System.gc()");
            GcEvent event = events.get(0);
            assertNotNull(event.collector());
            assertNotNull(event.cause());
            assertTrue(event.durationMs() >= 0);
            assertTrue(event.heapBeforeMb() >= 0);

            GcActivity activity = listener.lastMinute(1.5);
            assertTrue(activity.collectionsLastMinute() >= 1);
            assertEquals(1.5, activity.allocationRateMbPerSec());
        } finally {
            listener.stop();
        }
    }

    @Test
    void keepsTheLatestEventsOnly() {
        GcEventListener listener = new GcEventListener();
        long now = System.currentTimeMillis();
        for (int i = 0; i < GcEventListener.CAPACITY + 10; i++) {
            listener.add(new GcEvent(now, "G1 Young", "end of minor GC", "test", i, 10, 5));
        }
        List<GcEvent> recent = listener.recent();
        assertEquals(GcEventListener.CAPACITY, recent.size());
        // most recent first
        assertEquals(GcEventListener.CAPACITY + 9, recent.get(0).durationMs());
        assertEquals(5.0, recent.get(0).freedMb());
    }

    @Test
    void lastMinuteIgnoresOlderEvents() {
        GcEventListener listener = new GcEventListener();
        long now = System.currentTimeMillis();
        listener.add(new GcEvent(now - 120_000, "old", "a", "c", 500, 1, 1));
        listener.add(new GcEvent(now, "new", "a", "c", 30, 1, 1));
        listener.add(new GcEvent(now, "new", "a", "c", 10, 1, 1));

        GcActivity activity = listener.lastMinute(null);
        assertEquals(2, activity.collectionsLastMinute());
        assertEquals(30, activity.maxDurationMsLastMinute());
        assertEquals(40, activity.totalDurationMsLastMinute());
        assertNull(activity.allocationRateMbPerSec());
    }
}
