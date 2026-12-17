package com.fischer.heimdall.hibernate;

import com.fischer.heimdall.errors.ErrorRegistry;
import com.fischer.heimdall.tracing.HeimdallSpan;
import com.fischer.heimdall.tracing.HeimdallTrace;
import com.fischer.heimdall.tracing.TraceListener;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.HashMap;
import java.util.Map;

/**
 * The same select run many times in one request is almost always a lazy association
 * loaded in a loop: N+1. Marks the trace and reports it as a warning on the errors page,
 * grouped by statement and endpoint.
 */
@ApplicationScoped
public class NPlusOneDetector implements TraceListener {

    @ConfigProperty(name = "heimdall.hibernate.n-plus-one-threshold", defaultValue = "5")
    int threshold;

    @Inject
    ErrorRegistry errors;

    @Override
    public void completed(HeimdallTrace trace) {
        if (trace.getSpans() == null || threshold < 2) return;
        Map<String, Integer> selects = new HashMap<>();
        for (HeimdallSpan span : trace.getSpans()) {
            if ("sql".equals(span.getLayer()) && "select".equals(span.getTags().get("statement"))) {
                selects.merge(span.getMethodName(), 1, Integer::sum);
            }
        }
        selects.forEach((sql, count) -> {
            if (count < threshold) return;
            String endpoint = trace.getHttpMethod() + " " + (trace.getRoute() != null ? trace.getRoute() : trace.getPath());
            trace.addWarning("N+1: the same select ran " + count + " times: " + sql);
            errors.recordWarning("N+1 query", endpoint + " · " + sql,
                    "ran " + count + " times in one request; fetch the association with a join or a batch size",
                    trace.getId());
        });
    }
}
