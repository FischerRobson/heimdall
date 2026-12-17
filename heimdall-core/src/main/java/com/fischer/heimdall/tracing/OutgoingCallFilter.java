package com.fischer.heimdall.tracing;

import com.fischer.heimdall.config.HeimdallSettings;
import jakarta.ws.rs.client.ClientRequestContext;
import jakarta.ws.rs.client.ClientRequestFilter;
import jakarta.ws.rs.client.ClientResponseContext;
import jakarta.ws.rs.client.ClientResponseFilter;
import jakarta.ws.rs.ext.Provider;
import lombok.RequiredArgsConstructor;

import java.net.URI;
import java.util.UUID;

@Provider
@RequiredArgsConstructor
public class OutgoingCallFilter implements ClientRequestFilter, ClientResponseFilter {
    private static final String SPAN = "heimdall.span";
    private static final String START = "heimdall.start";

    private final TraceContext traceContext;

    private final HeimdallSettings settings;

    @Override
    public void filter(ClientRequestContext request) {
        if (settings == null || !settings.isEnabled() || traceContext == null) return;
        HeimdallTrace trace = traceContext.current();
        if (trace == null) return;

        URI uri = request.getUri();
        String target = uri.getScheme() + "://" + uri.getHost() + (uri.getPort() > 0 ? ":" + uri.getPort() : "");
        HeimdallSpan parent = traceContext.currentSpan();
        HeimdallSpan span = HeimdallSpan.builder()
                .id(UUID.randomUUID().toString())
                .parentId(parent == null ? null : parent.getId())
                .className(target)
                .methodName(request.getMethod() + " " + (uri.getRawPath() == null || uri.getRawPath().isEmpty() ? "/" : uri.getRawPath()))
                .layer("http-client")
                .startTime(System.currentTimeMillis())
                .build();
        span.getTags().put("method", request.getMethod());
        span.getTags().put("host", uri.getHost() == null ? "" : uri.getHost());

        trace.addSpan(span);
        request.setProperty(SPAN, span);
        request.setProperty(START, System.nanoTime());

        if (OtelBridge.currentTraceId() == null && trace.getTraceId() != null
                && request.getHeaders().getFirst(TraceParent.HEADER) == null) {
            String spanId = TraceParent.newSpanId();
            span.getTags().put("spanId", spanId);
            request.getHeaders().putSingle(TraceParent.HEADER, TraceParent.format(trace.getTraceId(), spanId));
        }
    }

    @Override
    public void filter(ClientRequestContext request, ClientResponseContext response) {
        if (!(request.getProperty(SPAN) instanceof HeimdallSpan span)) return;
        Object start = request.getProperty(START);
        long elapsedMs = start instanceof Long nanos ? (System.nanoTime() - nanos) / 1_000_000 : 0;
        span.setDuration(elapsedMs);
        span.getTags().put("status", String.valueOf(response.getStatus()));
        if (response.getStatus() >= 500) span.setError("HTTP " + response.getStatus());
    }
}
