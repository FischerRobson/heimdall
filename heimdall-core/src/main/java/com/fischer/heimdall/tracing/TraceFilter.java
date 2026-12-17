package com.fischer.heimdall.tracing;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.vertx.http.runtime.CurrentVertxRequest;
import io.vertx.core.http.HttpServerResponse;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerResponseContext;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.ext.Provider;
import lombok.RequiredArgsConstructor;
import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.errors.ErrorRegistry;
import com.fischer.heimdall.endpoints.EndpointStatsRegistry;
import com.fischer.heimdall.endpoints.RouteTemplates;
import com.fischer.heimdall.config.HeimdallSettings;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;
import org.jboss.resteasy.reactive.server.ServerResponseFilter;
import org.jboss.resteasy.reactive.server.SimpleResourceInfo;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.SequenceInputStream;
import java.lang.reflect.Array;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Provider
@ApplicationScoped
@RequiredArgsConstructor
public class TraceFilter {

    private static final int MAX_BODY_LENGTH = 4000;

    // hard cap on how many bytes/elements we ever buffer for a trace preview, independent
    // of the real payload size — this filter runs on every request the host app serves,
    // not just Heimdall's own, so a large upload/report response must never be fully
    // buffered/re-serialized here just to keep a 4000-char preview.
    private static final int MAX_CAPTURE_BYTES = 16_384;
    private static final int MAX_CAPTURE_ELEMENTS = 500;

    private final TraceContext traceContext;

    private final TraceRegistry traceRegistry;
    private final ErrorRegistry errors;

    private final ObjectMapper objectMapper;

    private final CurrentVertxRequest currentVertxRequest;

    // Heimdall's own REST resources (core and optional modules like heimdall-docker) all
    // live under this package. Matched by resource class rather than by path so it keeps
    // working whatever prefix the routes end up under — UriInfo.getPath() is relative to
    // the REST root path, and a host app could have its own routes starting with "/heimdall".
    private static final String HEIMDALL_PACKAGE = "com.fischer.heimdall.";

    private final HeimdallSettings settings;

    private final RouteTemplates routeTemplates;

    private final EndpointStatsRegistry endpointStats;

    // requests to these paths aren't traced (health checks, static files, noisy polling);
    // their endpoint stats are still counted
    @ConfigProperty(name = "heimdall.tracing.exclude-paths")
    Optional<List<String>> excludePaths;

    private volatile PathPatterns excluded;

    // optional modules' look at each finished trace (heimdall-hibernate: N+1)
    @jakarta.inject.Inject
    jakarta.enterprise.inject.Instance<TraceListener> listeners;

    @ConfigProperty(name = "heimdall.tracing.sample-rate", defaultValue = "1")
    double sampleRate;

    @ConfigProperty(name = "heimdall.monitor.slow-threshold", defaultValue = "500")
    long slowThresholdMs;

    @ServerRequestFilter
    public void requestFilter(ContainerRequestContext ctx, SimpleResourceInfo resourceInfo) {
        if (!settings.isEnabled()) return;
        // don't trace the dashboard's own polling — it would flood the registry
        if (isHeimdallResource(resourceInfo)) return;

        if (excludedPaths().matches(ctx.getUriInfo().getPath())) {
            countOnly(ctx.getMethod(), routeTemplates.of(resourceInfo));
            return;
        }

        // headers, cookies and bodies are kept only when their feature is on (both off
        // by default in prod); the method, path and query parameters always are
        boolean withHeaders          = settings.isOn(Feature.CAPTURE_HEADERS);
        boolean withBodies           = settings.isOn(Feature.CAPTURE_BODIES);
        Map<String, String> headers  = withHeaders ? extractHeaders(ctx) : null;
        Map<String, String> params   = extractParams(ctx);
        Map<String, String> cookies  = withHeaders ? extractCookies(ctx) : null;
        String requestBody           = withBodies ? extractRequestBody(ctx) : null;

        // the W3C trace id: OpenTelemetry's when the app traces with it, else the caller's
        String[] incoming = TraceParent.parse(ctx.getHeaderString(TraceParent.HEADER));
        String otelTraceId = OtelBridge.currentTraceId();
        String traceId = otelTraceId != null ? otelTraceId : incoming != null ? incoming[0] : TraceParent.newTraceId();

        HeimdallTrace trace = HeimdallTrace.builder()
                .id(UUID.randomUUID().toString())
                .traceId(traceId)
                .parentSpanId(incoming != null && (otelTraceId == null || otelTraceId.equals(incoming[0])) ? incoming[1] : null)
                .httpMethod(ctx.getMethod())
                .path(ctx.getUriInfo().getPath())
                .route(routeTemplates.of(resourceInfo))
                .startNanos(System.nanoTime())
                .startTime(System.currentTimeMillis())
                .timestamp(Instant.now())
                .requestHeaders(headers)
                .queryParams(params)
                .cookies(cookies)
                .requestBody(requestBody)
                .build();

        traceContext.startTrace(trace);

        // Register the trace when the HTTP response actually ends, not in the JAX-RS
        // response filter: an unmapped exception is answered by Quarkus' error handler,
        // which never runs response filters — those traces (the 500s, the ones that
        // matter most) used to be silently dropped.
        RoutingContext routingContext = currentVertxRequest.getCurrent();
        if (routingContext != null) {
            routingContext.addEndHandler(ignored -> complete(trace, routingContext));
        }
    }

    /**
     * Enriches the trace with what only JAX-RS knows (the response entity). Not called
     * when the request fails with an unmapped exception — {@link #complete} covers that.
     */
    @ServerResponseFilter
    public void responseFilter(ContainerRequestContext reqCtx, ContainerResponseContext resCtx) {
        if (!traceContext.hasActiveTrace()) return;

        HeimdallTrace trace = traceContext.endTrace();
        if (trace == null) return;

        trace.setStatus(resCtx.getStatus());
        if (settings.isOn(Feature.CAPTURE_HEADERS)) {
            trace.setResponseHeaders(extractResponseHeaders(resCtx));
        }
        if (settings.isOn(Feature.CAPTURE_BODIES)) {
            trace.setResponseBody(extractResponseBody(resCtx));
        }
    }

    /** An excluded path: no trace, but the request still counts in the endpoint stats. */
    private void countOnly(String httpMethod, String route) {
        RoutingContext routingContext = currentVertxRequest.getCurrent();
        if (routingContext == null || route == null) return;
        long start = System.nanoTime();
        routingContext.addEndHandler(ignored -> endpointStats.record(httpMethod, route,
                System.nanoTime() - start, routingContext.response().getStatusCode()));
    }

    private PathPatterns excludedPaths() {
        PathPatterns patterns = excluded;
        if (patterns == null) {
            patterns = PathPatterns.of(excludePaths == null ? null : excludePaths.orElse(null));
            excluded = patterns;
        }
        return patterns;
    }

    private void complete(HeimdallTrace trace, RoutingContext routingContext) {
        trace.setDuration(System.currentTimeMillis() - trace.getStartTime());

        // the response filter didn't run (or the error handler rewrote the response):
        // take status and headers from what was really sent
        HttpServerResponse response = routingContext.response();
        trace.setStatus(response.getStatusCode());
        if (trace.getResponseHeaders() == null && settings.isOn(Feature.CAPTURE_HEADERS)) {
            Map<String, String> headers = new HashMap<>();
            response.headers().forEach(h -> headers.merge(h.getKey().toLowerCase(),
                    Redactor.header(h.getKey(), h.getValue()), (a, b) -> a + ", " + b));
            trace.setResponseHeaders(headers);
        }

        if (listeners != null) {
            for (TraceListener listener : listeners) {
                try {
                    listener.completed(trace);
                } catch (RuntimeException e) {
                    // a module's bug must not cost the trace
                }
            }
        }
        if (TraceSampler.keep(trace, sampleRate, slowThresholdMs, () -> ThreadLocalRandom.current().nextDouble())) {
            traceRegistry.add(trace);
        }
        if (trace.getStatus() >= 500) recordError(trace, routingContext.failure());
        endpointStats.record(trace.getHttpMethod(), trace.getRoute(),
                System.nanoTime() - trace.getStartNanos(), trace.getStatus());
    }

    // an unmapped exception reaches here as the request's failure; a mapped one only as
    // the spans that failed (already recorded by the interceptor) or not at all
    private void recordError(HeimdallTrace trace, Throwable failure) {
        if (failure != null) {
            errors.record(failure, ErrorRegistry.Source.TRACE, trace.getId());
            return;
        }
        boolean spanFailed = trace.getSpans() != null && trace.getSpans().stream().anyMatch(s -> s.getError() != null);
        if (!spanFailed) errors.recordStatus(trace.getStatus(), trace.getHttpMethod() + " " + trace.getRoute(), trace.getId());
    }

    private boolean isHeimdallResource(SimpleResourceInfo resourceInfo) {
        if (resourceInfo == null || resourceInfo.getResourceClass() == null) return false;
        return resourceInfo.getResourceClass().getName().startsWith(HEIMDALL_PACKAGE);
    }

    private String extractRequestBody(ContainerRequestContext ctx) {
        if (!ctx.hasEntity() || !isTextual(ctx.getMediaType())) return null;

        try {
            InputStream in = ctx.getEntityStream();
            // only ever buffer the first MAX_CAPTURE_BYTES ourselves — stitch it back
            // together with whatever's left of the original stream so the real resource
            // method still sees the complete body, no matter how large it actually is.
            byte[] head = in.readNBytes(MAX_CAPTURE_BYTES);
            ctx.setEntityStream(new SequenceInputStream(new ByteArrayInputStream(head), in));

            if (head.length == 0) return null;
            // redact first, then truncate: a secret cut in half by the truncation would
            // no longer match. The 16 KB head is always longer than what is shown.
            return truncate(Redactor.body(new String(head, StandardCharsets.UTF_8), ctx.getMediaType().toString()));
        } catch (IOException e) {
            return null;
        }
    }

    private String extractResponseBody(ContainerResponseContext ctx) {
        Object entity = ctx.getEntity();
        if (entity == null || entity instanceof InputStream || entity instanceof byte[]) return null;

        MediaType mediaType = ctx.getMediaType();
        if (!isTextual(mediaType) || isTooLargeToCapture(entity)) return null;

        try {
            String body = mediaType.isCompatible(MediaType.APPLICATION_JSON_TYPE)
                    ? objectMapper.writeValueAsString(entity)
                    : String.valueOf(entity);
            return truncate(Redactor.body(body, mediaType.toString()));
        } catch (Exception e) {
            return null;
        }
    }

    private boolean isTooLargeToCapture(Object entity) {
        if (entity instanceof Collection<?> c) return c.size() > MAX_CAPTURE_ELEMENTS;
        if (entity instanceof Map<?, ?> m) return m.size() > MAX_CAPTURE_ELEMENTS;
        if (entity.getClass().isArray()) return Array.getLength(entity) > MAX_CAPTURE_ELEMENTS;
        return false;
    }

    private boolean isTextual(MediaType mediaType) {
        if (mediaType == null) return false;
        return mediaType.isCompatible(MediaType.APPLICATION_JSON_TYPE)
                || mediaType.isCompatible(MediaType.TEXT_PLAIN_TYPE)
                || mediaType.isCompatible(MediaType.APPLICATION_XML_TYPE)
                || mediaType.isCompatible(MediaType.TEXT_XML_TYPE)
                || mediaType.isCompatible(MediaType.APPLICATION_FORM_URLENCODED_TYPE);
    }

    private String truncate(String body) {
        if (body == null || body.length() <= MAX_BODY_LENGTH) return body;
        return body.substring(0, MAX_BODY_LENGTH) + "... (truncated)";
    }

    private Map<String, String> extractHeaders(ContainerRequestContext ctx) {
        Map<String, String> headers = new HashMap<>();
        ctx.getHeaders().forEach((k, v) -> headers.put(k.toLowerCase(), Redactor.header(k, String.join(", ", v))));
        return headers;
    }

    private Map<String, String> extractParams(ContainerRequestContext ctx) {
        Map<String, String> params = new HashMap<>();
        ctx.getUriInfo().getQueryParameters()
                .forEach((k, v) -> params.put(k, Redactor.value(k, String.join(", ", v))));
        return params;
    }

    private Map<String, String> extractCookies(ContainerRequestContext ctx) {
        Map<String, String> cookies = new HashMap<>();
        // values are masked whatever the name: session ids hide behind names like "sid"
        // or "connect.sid" that no list of sensitive words would catch
        ctx.getCookies().forEach((k, v) -> cookies.put(k, Redactor.MASK));
        return cookies;
    }

    private Map<String, String> extractResponseHeaders(ContainerResponseContext ctx) {
        Map<String, String> headers = new HashMap<>();
        ctx.getHeaders().forEach((k, v) -> {
            // one Set-Cookie per cookie: mask each before joining
            String value = v.stream()
                    .map(o -> Redactor.header(k, String.valueOf(o)))
                    .collect(java.util.stream.Collectors.joining(", "));
            headers.put(k.toLowerCase(), value);
        });
        return headers;
    }

}