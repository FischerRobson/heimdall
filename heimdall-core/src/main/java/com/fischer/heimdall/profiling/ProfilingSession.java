package com.fischer.heimdall.profiling;

import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jdk.jfr.consumer.RecordedEvent;
import jdk.jfr.consumer.RecordedFrame;
import jdk.jfr.consumer.RecordedMethod;
import jdk.jfr.consumer.RecordedStackTrace;
import jdk.jfr.consumer.RecordedThread;
import jdk.jfr.consumer.RecordingStream;
import org.jboss.logging.Logger;

import java.time.Duration;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;

/**
 * CPU sampling without an agent: a JFR stream of execution samples (every 20 ms per
 * running thread) folded into a call tree for a flame graph, plus virtual thread
 * pinning events (20 ms or longer).
 *
 * Started from the dashboard and stopped by it — or on its own after 5 minutes without
 * anyone reading the results, so a forgotten tab doesn't keep sampling forever.
 */
@ApplicationScoped
public class ProfilingSession {

    private static final Logger LOG = Logger.getLogger(ProfilingSession.class);

    static final Duration SAMPLE_PERIOD = Duration.ofMillis(20);
    static final Duration PINNED_THRESHOLD = Duration.ofMillis(20);
    static final long IDLE_STOP_MS = 5 * 60_000;
    static final int MAX_DEPTH = 128;
    static final int MAX_NODES = 50_000;
    static final int PINNED_CAPACITY = 100;

    private RecordingStream stream;
    private long startedAt;
    private volatile long lastReadAt;

    private FlameNode root = new FlameNode("all");
    private int nodes;
    private final Deque<PinnedEvent> pinned = new ArrayDeque<>();

    public record Status(boolean available, boolean sampling, long startedAt, long samples, int pinnedEvents) {}

    public synchronized Status status() {
        touch();
        return new Status(JfrSupport.available(), stream != null, startedAt, root.value, pinned.size());
    }

    public synchronized void start() {
        if (stream != null) return;
        if (!JfrSupport.available()) throw new UnsupportedOperationException("JFR is not available in this JVM");
        RecordingStream rs = new RecordingStream();
        rs.enable("jdk.ExecutionSample").withPeriod(SAMPLE_PERIOD);
        rs.enable("jdk.VirtualThreadPinned").withThreshold(PINNED_THRESHOLD).withStackTrace();
        // events are folded as they arrive: keep the stream's own buffer short
        rs.setMaxAge(Duration.ofSeconds(10));
        rs.onEvent("jdk.ExecutionSample", this::onSample);
        rs.onEvent("jdk.VirtualThreadPinned", this::onPinned);
        rs.startAsync();
        stream = rs;
        startedAt = System.currentTimeMillis();
        touch();
    }

    public void stop() {
        RecordingStream closing;
        synchronized (this) {
            closing = stream;
            stream = null;
        }
        if (closing == null) return;
        // outside the lock: the stream's thread may be waiting on it in onSample
        try {
            closing.close();
        } catch (RuntimeException e) {
            LOG.debug("closing the profiling stream failed", e);
        }
    }

    public synchronized void reset() {
        root = new FlameNode("all");
        nodes = 0;
        pinned.clear();
    }

    /** The call tree; nodes under 0.1% of the samples are left out to keep it small. */
    public synchronized FlameNode.View flameGraph() {
        touch();
        long min = Math.max(1, root.value / 1000);
        return root.view(min);
    }

    /** Most recent first. */
    public synchronized List<PinnedEvent> pinned() {
        touch();
        List<PinnedEvent> copy = new ArrayList<>(pinned);
        Collections.reverse(copy);
        return copy;
    }

    public boolean isSampling() {
        return stream != null;
    }

    @Scheduled(every = "30s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void stopWhenIdle() {
        if (stream != null && System.currentTimeMillis() - lastReadAt > IDLE_STOP_MS) {
            LOG.debug("nobody read the profile for 5 minutes, stopping it");
            stop();
        }
    }

    void onStop(@Observes ShutdownEvent event) {
        stop();
    }

    private void touch() {
        lastReadAt = System.currentTimeMillis();
    }

    void onSample(RecordedEvent event) {
        RecordedStackTrace trace = event.getStackTrace();
        if (trace == null) return;
        List<RecordedFrame> frames = trace.getFrames();
        synchronized (this) {
            root.value++;
            FlameNode node = root;
            // frames come leaf first; the flame graph grows from the outermost call
            int from = Math.min(frames.size(), MAX_DEPTH) - 1;
            for (int i = from; i >= 0; i--) {
                String name = frameName(frames.get(i));
                FlameNode next = node.child(name);
                if (next == null) {
                    if (nodes >= MAX_NODES) break;   // tree full: count the sample at this depth
                    next = node.addChild(name);
                    nodes++;
                }
                next.value++;
                node = next;
            }
        }
    }

    void onPinned(RecordedEvent event) {
        List<String> stack = new ArrayList<>();
        RecordedStackTrace trace = event.getStackTrace();
        if (trace != null) {
            for (RecordedFrame frame : trace.getFrames()) {
                if (stack.size() >= 30) break;
                stack.add(frameName(frame) + (frame.getLineNumber() > 0 ? ":" + frame.getLineNumber() : ""));
            }
        }
        RecordedThread thread = event.getThread();
        PinnedEvent pinnedEvent = new PinnedEvent(event.getStartTime().toEpochMilli(),
                event.getDuration().toMillis(),
                thread == null ? "?" : (thread.getJavaName() != null ? thread.getJavaName() : "virtual#" + thread.getJavaThreadId()),
                stack);
        synchronized (this) {
            if (pinned.size() >= PINNED_CAPACITY) pinned.removeFirst();
            pinned.addLast(pinnedEvent);
        }
    }

    private static String frameName(RecordedFrame frame) {
        RecordedMethod method = frame.getMethod();
        if (method == null) return "?";
        String type = method.getType() == null ? "?" : method.getType().getName();
        return type + "." + method.getName();
    }
}
