package com.fischer.heimdall.tracing;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class TracingRulesTest {

    private static HeimdallTrace trace(int status, long duration) {
        HeimdallTrace t = HeimdallTrace.builder().id("t").status(status).duration(duration).build();
        return t;
    }

    @Test
    void samplingAlwaysKeepsFailuresAndSlowRequests() {
        assertTrue(TraceSampler.keep(trace(500, 1), 0, 500, () -> 0.99));
        assertTrue(TraceSampler.keep(trace(200, 800), 0, 500, () -> 0.99));
        HeimdallTrace failedSpan = trace(200, 1);
        failedSpan.addSpan(HeimdallSpan.builder().id("s").error("boom").build());
        assertTrue(TraceSampler.keep(failedSpan, 0, 500, () -> 0.99));
    }

    @Test
    void samplingKeepsTheRateOfTheRest() {
        assertTrue(TraceSampler.keep(trace(200, 1), 1, 500, () -> 0.99));
        assertTrue(TraceSampler.keep(trace(200, 1), 0.1, 500, () -> 0.05));
        assertFalse(TraceSampler.keep(trace(200, 1), 0.1, 500, () -> 0.5));
        assertFalse(TraceSampler.keep(trace(404, 1), 0, 500, () -> 0.0), "a 4xx is not a failure of the app");
    }

    @Test
    void traceparentParsing() {
        String[] ids = TraceParent.parse("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
        assertArrayEquals(new String[]{"4bf92f3577b34da6a3ce929d0e0e4736", "00f067aa0ba902b7"}, ids);
        assertNull(TraceParent.parse(null));
        assertNull(TraceParent.parse("garbage"));
        assertNull(TraceParent.parse("ff-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01"));
        assertNull(TraceParent.parse("00-4bf92f3577b34da6a3ce929d0e0e4736-0000000000000000-01"));
        assertTrue(TraceParent.newTraceId().matches("[0-9a-f]{32}"));
        assertTrue(TraceParent.newSpanId().matches("[0-9a-f]{16}"));
    }

    @Test
    void includeByGlobAndAnnotation() {
        ClassMatcher matcher = ClassMatcher.of(List.of("com.fischer.heimdall.**.Trace*", "@java.lang.Deprecated", " "));
        assertTrue(matcher.matches(TraceRegistry.class));
        assertFalse(matcher.matches(HeimdallSpan.class));
        assertTrue(matcher.matches(Old.class));
        assertFalse(ClassMatcher.of(null).matches(TraceRegistry.class));
        assertTrue(ClassMatcher.glob("com.acme.*.Handler").matcher("com.acme.x.Handler").matches());
        assertFalse(ClassMatcher.glob("com.acme.*.Handler").matcher("com.acme.x.y.Handler").matches());
        // ** spans any number of packages, none included
        assertTrue(ClassMatcher.glob("com.acme.**.*Handler").matcher("com.acme.PriceHandler").matches());
        assertTrue(ClassMatcher.glob("com.acme.**.*Handler").matcher("com.acme.a.b.PriceHandler").matches());
        assertFalse(ClassMatcher.glob("com.acme.**.*Handler").matcher("com.acmex.PriceHandler").matches());
    }

    @Deprecated
    static class Old {}

    @Test
    void theRegistryAlsoCapsBytes() {
        TraceRegistry registry = new TraceRegistry();
        registry.limit = 100;
        registry.maxSize = new io.quarkus.runtime.configuration.MemorySize(java.math.BigInteger.valueOf(20_000));
        for (int i = 0; i < 10; i++) {
            registry.add(HeimdallTrace.builder().id("t" + i).requestBody("x".repeat(4000)).build());
        }
        assertTrue(registry.getAll().size() < 10, "kept " + registry.getAll().size());
        assertTrue(registry.bytes() <= 20_000);
        assertEquals("t9", registry.getAll().get(0).getId());
    }
}
