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

    public void addSpan(HeimdallSpan span) {
        if (spans == null) spans = new CopyOnWriteArrayList<>();
        spans.add(span);
    }
}