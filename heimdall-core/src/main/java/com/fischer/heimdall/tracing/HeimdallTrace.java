package com.fischer.heimdall.tracing;

import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

@Getter
@Setter
@Builder
public class HeimdallTrace {
    private String id;
    // W3C trace id (32 hex): OpenTelemetry's when the app uses it, the caller's from an
    // incoming traceparent, or a new one — what outgoing calls propagate
    private String traceId;
    // the caller's span id from an incoming traceparent, if any
    private String parentSpanId;
    private String httpMethod;
    private String path;
    // route template of the matched resource method, e.g. /orders/{id}; null when unknown
    private String route;
    private int status;
    private long startTime;
    private long duration;
    // System.nanoTime() at the start, for precise endpoint timings; not part of the JSON
    @JsonIgnore
    private long startNanos;
    private Instant timestamp;
    private Map<String, String> requestHeaders;
    private Map<String, String> queryParams;
    private Map<String, String> cookies;
    private String requestBody;
    private Map<String, String> responseHeaders;
    private String responseBody;
    // copy-on-write: spans of reactive calls can be added from other threads, even while
    // the trace is being serialized for /traces — and a trace only has a few dozen spans
    @Builder.Default
    private List<HeimdallSpan> spans = new CopyOnWriteArrayList<>();
    // what looks wrong without being an error, e.g. "N+1: select ... ×12"
    @Builder.Default
    private List<String> warnings = new CopyOnWriteArrayList<>();

    public void addWarning(String warning) {
        if (warnings == null) warnings = new CopyOnWriteArrayList<>();
        if (!warnings.contains(warning)) warnings.add(warning);
    }

    /**
     * A rough size in memory (strings count twice: UTF-16), for the registry's byte cap.
     * Precision doesn't matter, the order of magnitude does: one trace with a 4 KB body
     * weighs more than fifty without.
     */
    public long estimatedBytes() {
        long bytes = 600;
        bytes += 2L * (length(path) + length(route) + length(requestBody) + length(responseBody));
        bytes += mapBytes(requestHeaders) + mapBytes(responseHeaders) + mapBytes(queryParams) + mapBytes(cookies);
        if (spans != null) {
            for (HeimdallSpan span : spans) {
                bytes += 300 + 2L * (length(span.getClassName()) + length(span.getMethodName()) + length(span.getError()));
                bytes += mapBytes(span.getTags());
            }
        }
        return bytes;
    }

    private static int length(String s) {
        return s == null ? 0 : s.length();
    }

    private static long mapBytes(Map<String, String> map) {
        if (map == null) return 0;
        long bytes = 0;
        for (Map.Entry<String, String> e : map.entrySet()) bytes += 64 + 2L * (length(e.getKey()) + length(e.getValue()));
        return bytes;
    }

    public void addSpan(HeimdallSpan span) {
        if (spans == null) spans = new CopyOnWriteArrayList<>();
        spans.add(span);
    }
}