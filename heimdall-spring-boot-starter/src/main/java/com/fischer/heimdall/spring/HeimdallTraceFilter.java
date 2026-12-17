package com.fischer.heimdall.spring;

import com.fischer.heimdall.tracing.HeimdallTrace;
import com.fischer.heimdall.tracing.OtelBridge;
import com.fischer.heimdall.tracing.PathPatterns;
import com.fischer.heimdall.tracing.Redactor;
import com.fischer.heimdall.tracing.TraceParent;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerMapping;

import java.io.IOException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Every request outside /heimdall: a trace (unless its path is excluded) and the endpoint's
 * stats, by Spring MVC's route pattern (/orders/{id}), so /orders/1 and /orders/2 are one row.
 */
public class HeimdallTraceFilter extends OncePerRequestFilter {

    private final HeimdallState state;
    private final SpringTraceContext context;
    private final PathPatterns excluded;

    HeimdallTraceFilter(HeimdallState state, SpringTraceContext context, HeimdallProperties properties) {
        this.state = state;
        this.context = context;
        this.excluded = PathPatterns.of(properties.getTracing().getExcludePaths());
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = path(request);
        return path.equals("/heimdall") || path.startsWith("/heimdall/");
    }

    private static String path(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String ctx = request.getContextPath();
        return ctx != null && !ctx.isEmpty() && uri.startsWith(ctx) ? uri.substring(ctx.length()) : uri;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = path(request);
        boolean traced = !excluded.matches(path);
        long startNanos = System.nanoTime();
        HeimdallTrace trace = null;
        if (traced) {
            String[] incoming = TraceParent.parse(request.getHeader(TraceParent.HEADER));
            String otel = OtelBridge.currentTraceId();
            trace = HeimdallTrace.builder()
                    .id(UUID.randomUUID().toString())
                    .traceId(otel != null ? otel : incoming != null ? incoming[0] : TraceParent.newTraceId())
                    .parentSpanId(incoming != null && otel == null ? incoming[1] : null)
                    .httpMethod(request.getMethod())
                    .path(path)
                    .startNanos(startNanos)
                    .startTime(System.currentTimeMillis())
                    .timestamp(Instant.now())
                    .queryParams(params(request))
                    .build();
            context.start(trace);
        }
        Throwable failure = null;
        try {
            chain.doFilter(request, response);
        } catch (IOException | ServletException | RuntimeException e) {
            failure = e;
            throw e;
        } finally {
            long elapsed = System.nanoTime() - startNanos;
            // an exception leaving the filter is answered with a 500 by the container
            int status = failure != null && response.getStatus() < 400 ? 500 : response.getStatus();
            Object pattern = request.getAttribute(HandlerMapping.BEST_MATCHING_PATTERN_ATTRIBUTE);
            // no handler matched (404, static files): one row for all, not one per path
            String route = pattern != null ? pattern.toString() : status == 404 ? "(unmatched)" : path;
            state.endpoints.record(request.getMethod(), route, elapsed, status);
            if (trace != null) {
                context.end();
                trace.setRoute(route);
                trace.setStatus(status);
                trace.setDuration(elapsed / 1_000_000);
                state.traces.add(trace);
            }
        }
    }

    private static Map<String, String> params(HttpServletRequest request) {
        Map<String, String> params = new LinkedHashMap<>();
        request.getParameterMap().forEach((k, v) -> params.put(k, Redactor.value(k, v.length == 0 ? "" : v[0])));
        return params;
    }
}
