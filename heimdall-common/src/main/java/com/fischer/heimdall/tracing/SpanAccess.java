package com.fischer.heimdall.tracing;

/** The span the current request or call is in, as the framework integration tracks it. */
public interface SpanAccess {

    /** Null outside a traced request. */
    HeimdallSpan currentSpan();
}
