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

    private String traceId;

    private String parentSpanId;
    private String httpMethod;
    private String path;

    private String route;
    private int status;
    private long startTime;
    private long duration;

    @JsonIgnore
    private long startNanos;
    private Instant timestamp;
    private Map<String, String> requestHeaders;
    private Map<String, String> queryParams;
    private Map<String, String> cookies;
    private String requestBody;
    private Map<String, String> responseHeaders;
    private String responseBody;

    @Builder.Default
    private List<HeimdallSpan> spans = new CopyOnWriteArrayList<>();

    @Builder.Default
    private List<String> warnings = new CopyOnWriteArrayList<>();

    public void addWarning(String warning) {
        if (warnings == null) warnings = new CopyOnWriteArrayList<>();
        if (!warnings.contains(warning)) warnings.add(warning);
    }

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