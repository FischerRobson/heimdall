package com.fischer.heimdall.alerts;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class AlertEngineTest {

    private final AlertEngine engine = new AlertEngine();

    private List<Alert> heap(double value, long now) {
        return engine.evaluate(AlertRule.HEAP, 90, 60_000, Map.of("", value), now);
    }

    @Test
    void firesOnlyAfterStayingAboveForTheDuration() {
        assertTrue(heap(95, 0).isEmpty());
        assertEquals("pending", engine.active().get(0).status());
        assertTrue(heap(96, 30_000).isEmpty());
        List<Alert> fired = heap(97, 60_000);
        assertEquals(1, fired.size());
        assertEquals("firing", fired.get(0).status());
        assertEquals(97, fired.get(0).value());
        assertEquals("heap used is 97% (threshold 90%)", fired.get(0).message());
        // firing stays firing without firing again
        assertTrue(heap(98, 90_000).isEmpty());
        assertEquals("firing", engine.active().get(0).status());
    }

    @Test
    void aBlipBelowTheThresholdCancelsPending() {
        heap(95, 0);
        heap(80, 30_000);
        assertTrue(engine.active().isEmpty());
        assertTrue(heap(95, 60_000).isEmpty(), "the duration starts over");
        assertTrue(engine.history().isEmpty());
    }

    @Test
    void resolvesOnlyBelowNinetyPercentOfTheThreshold() {
        heap(95, 0);
        heap(95, 60_000);
        assertTrue(heap(85, 70_000).isEmpty(), "85 is under 90 but above 81: still firing");
        assertEquals("firing", engine.active().get(0).status());
        List<Alert> resolved = heap(80, 80_000);
        assertEquals("resolved", resolved.get(0).status());
        assertEquals(80_000, resolved.get(0).resolvedAt());
        assertTrue(engine.active().isEmpty());
        assertEquals(1, engine.history().size());
    }

    @Test
    void zeroDurationFiresAtOnceAndAZeroThresholdResolvesAtZero() {
        List<Alert> fired = engine.evaluate(AlertRule.DEADLOCK, 0, 0, Map.of("", 2.0), 0);
        assertEquals("firing", fired.get(0).status());
        assertEquals("resolved", engine.evaluate(AlertRule.DEADLOCK, 0, 0, Map.of("", 0.0), 1).get(0).status());
    }

    @Test
    void eachSubjectIsItsOwnAlertAndAVanishedOneResolves() {
        engine.evaluate(AlertRule.ENDPOINT_P95, 1000, 0, Map.of("GET /a", 2000.0, "GET /b", 1500.0, "GET /c", 10.0), 0);
        assertEquals(2, engine.active().size());
        List<Alert> changed = engine.evaluate(AlertRule.ENDPOINT_P95, 1000, 0, Map.of("GET /a", 2000.0), 1);
        assertEquals(1, changed.size());
        assertEquals("GET /b", changed.get(0).subject());
        assertEquals("resolved", changed.get(0).status());
        assertEquals("p95 over the last minute of GET /b no longer reported", changed.get(0).message());
        // other rules' alerts are untouched by this rule's readings
        heap(95, 0);
        engine.evaluate(AlertRule.ENDPOINT_P95, 1000, 0, Map.of(), 2);
        assertEquals(1, engine.active().size());
        assertEquals("heap", engine.active().get(0).rule());
    }

    @Test
    void historyIsBounded() {
        for (int i = 0; i < AlertEngine.HISTORY + 10; i++) {
            engine.evaluate(AlertRule.DEADLOCK, 0, 0, Map.of("", 1.0), i * 2L);
            engine.evaluate(AlertRule.DEADLOCK, 0, 0, Map.of("", 0.0), i * 2L + 1);
        }
        assertEquals(AlertEngine.HISTORY, engine.history().size());
        assertTrue(engine.history().get(0).resolvedAt() > engine.history().get(1).resolvedAt(), "newest first");
    }
}
