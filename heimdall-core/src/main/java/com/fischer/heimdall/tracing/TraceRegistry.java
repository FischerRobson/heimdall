package com.fischer.heimdall.tracing;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;

@ApplicationScoped
public class TraceRegistry {

    @ConfigProperty(name = "heimdall.traces.limit", defaultValue = "100")
    int limit;

    // a cap in bytes as well: a hundred traces with 4 KB bodies and many spans weigh far
    // more than a hundred without (null in unit tests: no byte cap)
    @ConfigProperty(name = "heimdall.traces.max-size", defaultValue = "16M")
    io.quarkus.runtime.configuration.MemorySize maxSize;

    private final LinkedList<HeimdallTrace> traces = new LinkedList<>();
    // estimated size of each trace, in the same order
    private final LinkedList<Long> sizes = new LinkedList<>();
    private long totalBytes;
    // how many traces were ever added: a cursor for "what's new" (the live stream)
    private long added;

    public synchronized void add(HeimdallTrace trace) {
        if (trace == null) return;
        // at least one, like ThreadDumpHistory: with 0 the removeLast() below threw on an
        // empty list at the end of every request
        while (traces.size() >= Math.max(limit, 1)) {
            removeOldest();
        }
        long bytes = trace.estimatedBytes();
        traces.addFirst(trace);
        sizes.addFirst(bytes);
        totalBytes += bytes;
        added++;
        // the newest stays even when it alone is over the cap
        long cap = maxSize == null ? Long.MAX_VALUE : maxSize.asLongValue();
        while (totalBytes > cap && traces.size() > 1) {
            removeOldest();
        }
    }

    /** The cursor after the latest trace. */
    public synchronized long cursor() {
        return added;
    }

    /** Traces added after {@code cursor} that are still kept, oldest first. */
    public synchronized List<HeimdallTrace> since(long cursor) {
        int fresh = (int) Math.min(traces.size(), Math.max(0, added - cursor));
        List<HeimdallTrace> result = new ArrayList<>(traces.subList(0, fresh));
        java.util.Collections.reverse(result);
        return result;
    }

    public synchronized List<HeimdallTrace> getAll() {
        return new ArrayList<>(traces);
    }

    public synchronized List<HeimdallTrace> getByMethod(String method) {
        return traces.stream()
                .filter(t -> method.equalsIgnoreCase(t.getHttpMethod()))
                .toList();
    }

    public synchronized List<HeimdallTrace> getErrors() {
        return traces.stream()
                .filter(t -> t.getStatus() >= 400)
                .toList();
    }

    private void removeOldest() {
        traces.removeLast();
        totalBytes -= sizes.removeLast();
    }

    /** Estimated bytes held. */
    public synchronized long bytes() {
        return totalBytes;
    }

    public synchronized void clear() {
        traces.clear();
        sizes.clear();
        totalBytes = 0;
    }
}