package com.fischer.heimdall.tracing;

/**
 * Called when a request's trace is finished, before it is sampled and kept: optional
 * modules look at the whole request here (heimdall-hibernate finds N+1 queries). A
 * listener may add warnings to the trace; it must be quick and must not throw (if it
 * does, the trace is kept anyway).
 */
public interface TraceListener {

    void completed(HeimdallTrace trace);
}
