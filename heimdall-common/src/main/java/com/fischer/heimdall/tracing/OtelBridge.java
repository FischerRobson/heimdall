package com.fischer.heimdall.tracing;

import java.lang.reflect.Method;

/**
 * Reads the current OpenTelemetry trace id when the application uses OpenTelemetry
 * (quarkus-opentelemetry), without Heimdall depending on it: the API is looked up once,
 * by reflection, and everything here answers null when it isn't there.
 */
public final class OtelBridge {

    private static final Method CURRENT;
    private static final Method SPAN_CONTEXT;
    private static final Method TRACE_ID;
    private static final Method IS_VALID;
    // the API alone comes with many libraries (Micrometer pulls it in); only the SDK
    // means something actually traces
    private static final boolean SDK = exists("io.opentelemetry.sdk.OpenTelemetrySdk");

    static {
        Method current = null, spanContext = null, traceId = null, isValid = null;
        try {
            Class<?> span = Class.forName("io.opentelemetry.api.trace.Span", false, OtelBridge.class.getClassLoader());
            Class<?> context = Class.forName("io.opentelemetry.api.trace.SpanContext", false, OtelBridge.class.getClassLoader());
            current = span.getMethod("current");
            spanContext = span.getMethod("getSpanContext");
            traceId = context.getMethod("getTraceId");
            isValid = context.getMethod("isValid");
        } catch (ReflectiveOperationException | LinkageError e) {
            current = null;
        }
        CURRENT = current;
        SPAN_CONTEXT = spanContext;
        TRACE_ID = traceId;
        IS_VALID = isValid;
    }

    private OtelBridge() {}

    /** OpenTelemetry's SDK is there (quarkus-opentelemetry): spans are recorded and exported. */
    public static boolean present() {
        return SDK && CURRENT != null;
    }

    private static boolean exists(String className) {
        try {
            Class.forName(className, false, OtelBridge.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException | LinkageError e) {
            return false;
        }
    }

    /** The trace id of the OpenTelemetry span active on this thread, or null. */
    public static String currentTraceId() {
        if (CURRENT == null) return null;
        try {
            Object context = SPAN_CONTEXT.invoke(CURRENT.invoke(null));
            return Boolean.TRUE.equals(IS_VALID.invoke(context)) ? (String) TRACE_ID.invoke(context) : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }
}
