package com.fischer.heimdall.tracing;

import java.util.function.DoubleSupplier;

/**
 * Which finished traces the registry keeps (heimdall.tracing.sample-rate, 0–1, all by
 * default). Failed, slow and warned-about ones always: they are the ones worth opening. Endpoint and
 * error stats count every request either way.
 */
public final class TraceSampler {

    private TraceSampler() {}

    public static boolean keep(HeimdallTrace trace, double rate, long slowMs, DoubleSupplier random) {
        if (rate >= 1) return true;
        if (trace.getStatus() >= 500 || trace.getDuration() >= slowMs) return true;
        if (trace.getSpans() != null && trace.getSpans().stream().anyMatch(s -> s.getError() != null)) return true;
        if (trace.getWarnings() != null && !trace.getWarnings().isEmpty()) return true;
        return rate > 0 && random.getAsDouble() < rate;
    }
}
