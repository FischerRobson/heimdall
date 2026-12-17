package com.fischer.heimdall.spring;

import com.fischer.heimdall.tracing.HeimdallSpan;
import com.fischer.heimdall.tracing.HeimdallTrace;
import com.fischer.heimdall.tracing.SpanAccess;

import java.util.ArrayDeque;
import java.util.Deque;

/** The trace of the request on this thread (Spring MVC: one thread per request). */
public class SpringTraceContext implements SpanAccess {

    private final ThreadLocal<HeimdallTrace> trace = new ThreadLocal<>();
    private final ThreadLocal<Deque<HeimdallSpan>> stack = new ThreadLocal<>();

    void start(HeimdallTrace t) {
        trace.set(t);
        stack.set(new ArrayDeque<>());
    }

    HeimdallTrace end() {
        HeimdallTrace t = trace.get();
        trace.remove();
        stack.remove();
        return t;
    }

    HeimdallTrace current() {
        return trace.get();
    }

    void push(HeimdallSpan span) {
        Deque<HeimdallSpan> spans = stack.get();
        HeimdallTrace t = trace.get();
        if (spans == null || t == null) return;
        HeimdallSpan parent = spans.peek();
        if (parent != null) span.setParentId(parent.getId());
        spans.push(span);
        t.addSpan(span);
    }

    void pop(HeimdallSpan span) {
        Deque<HeimdallSpan> spans = stack.get();
        if (spans != null) spans.removeFirstOccurrence(span);
    }

    @Override
    public HeimdallSpan currentSpan() {
        Deque<HeimdallSpan> spans = stack.get();
        return spans == null ? null : spans.peek();
    }
}
