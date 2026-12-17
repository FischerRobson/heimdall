package com.fischer.heimdall.tracing;

import io.vertx.core.Context;
import io.vertx.core.Vertx;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Deque;
import java.util.concurrent.ConcurrentLinkedDeque;

@ApplicationScoped
public class TraceContext implements SpanAccess {
    private static final String TRACE_KEY = "heimdall.trace";
    private static final String STACK_KEY = "heimdall.spanStack";

    private static final ThreadLocal<HeimdallTrace> fallbackTrace = new ThreadLocal<>();
    private static final ThreadLocal<Deque<HeimdallSpan>> fallbackStack = new ThreadLocal<>();

    @PostConstruct
    void init() {
        Heimdall.register(this);
    }

    public void startTrace(HeimdallTrace trace) {
        Context ctx = Vertx.currentContext();
        if (ctx != null) {
            ctx.putLocal(TRACE_KEY, trace);
            ctx.putLocal(STACK_KEY, new ConcurrentLinkedDeque<HeimdallSpan>());
        } else {
            fallbackTrace.set(trace);
            fallbackStack.set(new ConcurrentLinkedDeque<>());
        }
    }

    public void startSpan(HeimdallSpan span) {
        Deque<HeimdallSpan> stack = stack();
        if (stack == null) return;

        HeimdallSpan parent = stack.peek();
        if (parent != null) {
            span.setParentId(parent.getId());
        }

        stack.push(span);

        HeimdallTrace trace = trace();
        if (trace != null) trace.addSpan(span);
    }

    public void endSpan(HeimdallSpan span, long duration, String error) {
        span.setDuration(duration);
        span.setError(error);
        popSpan(span);
    }

    public void popSpan(HeimdallSpan span) {
        Deque<HeimdallSpan> stack = stack();
        if (stack != null) {
            stack.removeFirstOccurrence(span);
        }
    }

    public HeimdallTrace endTrace() {
        HeimdallTrace trace = trace();

        Context ctx = Vertx.currentContext();
        if (ctx != null) {
            ctx.removeLocal(TRACE_KEY);
            ctx.removeLocal(STACK_KEY);
        } else {
            fallbackTrace.remove();
            fallbackStack.remove();
        }

        return trace;
    }

    public HeimdallTrace current() {
        return trace();
    }

    public HeimdallSpan currentSpan() {
        Deque<HeimdallSpan> stack = stack();
        return stack == null ? null : stack.peek();
    }

    public boolean hasActiveTrace() {
        return trace() != null;
    }

    private HeimdallTrace trace() {
        Context ctx = Vertx.currentContext();
        return ctx != null ? ctx.getLocal(TRACE_KEY) : fallbackTrace.get();
    }

    private Deque<HeimdallSpan> stack() {
        Context ctx = Vertx.currentContext();
        return ctx != null ? ctx.getLocal(STACK_KEY) : fallbackStack.get();
    }
}
