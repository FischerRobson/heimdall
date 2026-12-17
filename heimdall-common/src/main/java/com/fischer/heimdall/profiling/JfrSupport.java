package com.fischer.heimdall.profiling;

public final class JfrSupport {
    private static final boolean AVAILABLE = check();

    private JfrSupport() {}

    public static boolean available() {
        return AVAILABLE;
    }

    private static boolean check() {
        try {
            return jdk.jfr.FlightRecorder.isAvailable();
        } catch (Throwable t) {
            return false;
        }
    }
}
