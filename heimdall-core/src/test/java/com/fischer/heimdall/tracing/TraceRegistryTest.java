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

    private static HeimdallTrace trace(String id) {
        return HeimdallTrace.builder().id(id).build();
    }
}
