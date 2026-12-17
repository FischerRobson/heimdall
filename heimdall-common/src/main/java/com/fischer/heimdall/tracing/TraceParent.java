package com.fischer.heimdall.tracing;

import java.util.HexFormat;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/** W3C Trace Context: {@code traceparent: 00-<32 hex trace id>-<16 hex parent id>-<flags>}. */
public final class TraceParent {

    public static final String HEADER = "traceparent";
    private static final Pattern FORMAT = Pattern.compile("^[0-9a-f]{2}-([0-9a-f]{32})-([0-9a-f]{16})-[0-9a-f]{2}$");
    private static final String ZERO_TRACE = "0".repeat(32);
    private static final String ZERO_SPAN = "0".repeat(16);

    private TraceParent() {}

    /** @return {traceId, parentSpanId}, or null when the header is missing or invalid */
    public static String[] parse(String header) {
        if (header == null) return null;
        var m = FORMAT.matcher(header.trim().toLowerCase());
        if (!m.matches() || m.group(1).equals(ZERO_TRACE) || m.group(2).equals(ZERO_SPAN)) return null;
        // version ff is forbidden by the spec
        if (header.trim().startsWith("ff")) return null;
        return new String[]{m.group(1), m.group(2)};
    }

    public static String format(String traceId, String spanId) {
        return "00-" + traceId + "-" + spanId + "-01";
    }

    public static String newTraceId() {
        return random(16);
    }

    public static String newSpanId() {
        return random(8);
    }

    private static String random(int bytes) {
        byte[] b = new byte[bytes];
        do {
            ThreadLocalRandom.current().nextBytes(b);
        } while (allZero(b));
        return HexFormat.of().formatHex(b);
    }

    private static boolean allZero(byte[] b) {
        for (byte x : b) if (x != 0) return false;
        return true;
    }
}
