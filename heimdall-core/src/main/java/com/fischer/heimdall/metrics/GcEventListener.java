package com.fischer.heimdall.metrics;

import com.fischer.heimdall.config.HeimdallSettings;
import com.sun.management.GarbageCollectionNotificationInfo;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import javax.management.ListenerNotFoundException;
import javax.management.Notification;
import javax.management.NotificationEmitter;
import javax.management.NotificationListener;
import javax.management.openmbean.CompositeData;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/**
 * Keeps the last GC events the JVM announces: each collection with its duration, cause
 * and heap before/after. Listening costs nothing between collections.
 */
@ApplicationScoped
public class GcEventListener {

    private static final Logger LOG = Logger.getLogger(GcEventListener.class);

    static final int CAPACITY = 200;
    private static final long MINUTE_MS = 60_000;
    // a pause this long gets a marker on the charts
    static final long LONG_PAUSE_MS = 250;

    @Inject
    com.fischer.heimdall.events.EventLog eventLog;

    @Inject
    HeimdallSettings settings;

    private final Deque<GcEvent> events = new ArrayDeque<>();
    private final List<NotificationEmitter> registered = new ArrayList<>();
    private final NotificationListener listener = this::onNotification;

    void onStart(@Observes StartupEvent event) {
        if (settings != null && !settings.isEnabled()) return;
        start();
    }

    void onStop(@Observes ShutdownEvent event) {
        stop();
    }

    synchronized void start() {
        if (!registered.isEmpty()) return;
        for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (gc instanceof NotificationEmitter emitter) {
                emitter.addNotificationListener(listener, null, null);
                registered.add(emitter);
            }
        }
    }

    synchronized void stop() {
        for (NotificationEmitter emitter : registered) {
            try {
                emitter.removeNotificationListener(listener);
            } catch (ListenerNotFoundException ignored) {
                // already gone
            }
        }
        registered.clear();
    }

    private void onNotification(Notification notification, Object handback) {
        if (!GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION.equals(notification.getType())) return;
        try {
            GarbageCollectionNotificationInfo info =
                    GarbageCollectionNotificationInfo.from((CompositeData) notification.getUserData());
            add(new GcEvent(
                    System.currentTimeMillis(),
                    info.getGcName(),
                    info.getGcAction(),
                    info.getGcCause(),
                    info.getGcInfo().getDuration(),
                    totalMb(info.getGcInfo().getMemoryUsageBeforeGc()),
                    totalMb(info.getGcInfo().getMemoryUsageAfterGc())));
        } catch (RuntimeException e) {
            // runs on the JVM's notification thread: never let anything escape
            LOG.debug("could not read a GC notification", e);
        }
    }

    synchronized void add(GcEvent event) {
        if (events.size() >= CAPACITY) events.removeFirst();
        events.addLast(event);
        if (event.durationMs() >= LONG_PAUSE_MS && eventLog != null) {
            eventLog.record("gc", event.collector() + " took " + event.durationMs() + " ms (" + event.cause() + ")");
        }
    }

    /** Most recent first. */
    public synchronized List<GcEvent> recent() {
        List<GcEvent> copy = new ArrayList<>(events);
        java.util.Collections.reverse(copy);
        return copy;
    }

    public synchronized GcActivity lastMinute(Double allocationRateMbPerSec) {
        long since = System.currentTimeMillis() - MINUTE_MS;
        int count = 0;
        long max = 0;
        long total = 0;
        for (GcEvent event : events) {
            if (event.timestamp() < since) continue;
            count++;
            max = Math.max(max, event.durationMs());
            total += event.durationMs();
        }
        return new GcActivity(count, max, total, allocationRateMbPerSec);
    }

    // heap pools only: the notification also lists non-heap pools (metaspace, code cache)
    private static double totalMb(Map<String, MemoryUsage> usage) {
        long bytes = 0;
        for (var pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() != java.lang.management.MemoryType.HEAP) continue;
            MemoryUsage u = usage.get(pool.getName());
            if (u != null) bytes += u.getUsed();
        }
        return Math.round(bytes / 1024.0 / 1024.0 * 10.0) / 10.0;
    }
}
