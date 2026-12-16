package com.fischer.heimdall.tracing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TraceRegistryTest {

    @Test
    void keepsTheNewestTracesUpToTheLimit() {
        TraceRegistry registry = new TraceRegistry();
        registry.limit = 2;

        registry.add(trace("a"));
        registry.add(trace("b"));
        registry.add(trace("c"));

        assertEquals("c", registry.getAll().get(0).getId());
        assertEquals(2, registry.getAll().size());
    }

    @Test
    void aLimitOfZeroDoesNotThrowAndKeepsTheLatestTrace() {
        TraceRegistry registry = new TraceRegistry();
        registry.limit = 0;

        registry.add(trace("a"));
        registry.add(trace("b"));

        assertEquals(1, registry.getAll().size());
        assertEquals("b", registry.getAll().get(0).getId());
    }

    @Test
    void sinceReturnsWhatWasAddedAfterTheCursorOldestFirst() {
        TraceRegistry registry = new TraceRegistry();
        registry.limit = 3;
        registry.add(trace("a"));
        long cursor = registry.cursor();
        registry.add(trace("b"));
        registry.add(trace("c"));
        assertEquals(java.util.List.of("b", "c"), registry.since(cursor).stream().map(HeimdallTrace::getId).toList());
        assertTrue(registry.since(registry.cursor()).isEmpty());
        // more added than kept: only what is still there
        registry.add(trace("d"));
        registry.add(trace("e"));
        registry.add(trace("f"));
        assertEquals(java.util.List.of("d", "e", "f"), registry.since(cursor).stream().map(HeimdallTrace::getId).toList());
    }

    private static HeimdallTrace trace(String id) {
        return HeimdallTrace.builder().id(id).build();
    }
}
