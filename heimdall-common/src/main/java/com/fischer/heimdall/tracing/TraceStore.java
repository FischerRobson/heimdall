package com.fischer.heimdall.tracing;







import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

public class TraceStore {
    protected int limit = 100;

    protected long maxBytes = 16L * 1024 * 1024;

    public synchronized void configure(int limit, long maxBytes) {
        this.limit = limit;
        this.maxBytes = maxBytes;
    }

    private final LinkedList<HeimdallTrace> traces = new LinkedList<>();

    private final LinkedList<Long> sizes = new LinkedList<>();
    private long totalBytes;

    private long added;

    public synchronized void add(HeimdallTrace trace) {
        if (trace == null) return;

        while (traces.size() >= Math.max(limit, 1)) {
            removeOldest();
        }
        long bytes = trace.estimatedBytes();
        traces.addFirst(trace);
        sizes.addFirst(bytes);
        totalBytes += bytes;
        added++;

        long cap = maxBytes <= 0 ? Long.MAX_VALUE : maxBytes;
        while (totalBytes > cap && traces.size() > 1) {
            removeOldest();
        }
    }

    public synchronized long cursor() {
        return added;
    }

    public synchronized List<HeimdallTrace> since(long cursor) {
        int fresh = (int) Math.min(traces.size(), Math.max(0, added - cursor));
        List<HeimdallTrace> result = new ArrayList<>(traces.subList(0, fresh));
        Collections.reverse(result);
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

    public synchronized long bytes() {
        return totalBytes;
    }

    public synchronized void clear() {
        traces.clear();
        sizes.clear();
        totalBytes = 0;
    }
}