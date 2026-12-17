package com.fischer.heimdall.metrics;

import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.jvm.JvmSources;
import com.sun.management.GarbageCollectionNotificationInfo;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import lombok.extern.jbosslog.JBossLog;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.MemoryType;
import java.lang.management.MemoryUsage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.management.ListenerNotFoundException;
import javax.management.MBeanServerConnection;
import javax.management.Notification;
import javax.management.NotificationEmitter;
import javax.management.NotificationListener;
import javax.management.ObjectName;
import javax.management.openmbean.CompositeData;

@ApplicationScoped
@JBossLog
public class GcEventListener {
    static final int CAPACITY = 200;
    private static final long MINUTE_MS = 60_000;

    static final long LONG_PAUSE_MS = 250;

    @Inject
    EventLog eventLog;

    @Inject
    HeimdallSettings settings;

    private final Deque<GcEvent> events = new ArrayDeque<>();

    @Inject
    JvmSource source;

    private final List<ObjectName> registered = new ArrayList<>();
    private MBeanServerConnection registeredOn;
    private volatile Set<String> heapPools = Set.of();
    private final NotificationListener listener = this::onNotification;

    void onStart(@Observes StartupEvent event) {
        if (settings != null && !settings.isEnabled()) return;
        start();
    }

    void onStop(@Observes ShutdownEvent event) {
        stop();
    }

    private JvmSource jvm() {
        return source != null ? source : JvmSources.LOCAL;
    }

    public synchronized void start() {
        if (!registered.isEmpty()) return;
        try {
            MBeanServerConnection connection = jvm().connection();
            Set<String> heap = new HashSet<>();
            for (var pool : jvm().memoryPools()) {
                if (pool.getType() == MemoryType.HEAP) heap.add(pool.getName());
            }
            heapPools = Set.copyOf(heap);
            for (GarbageCollectorMXBean gc : jvm().garbageCollectors()) {
                connection.addNotificationListener(gc.getObjectName(), listener, null, null);
                registered.add(gc.getObjectName());
            }
            registeredOn = connection;
        } catch (Exception e) {
            log.debugv("could not listen to GC notifications: {0}", e.toString());
            registered.clear();
        }
    }

    public synchronized void stop() {
        for (ObjectName name : registered) {
            try {
                registeredOn.removeNotificationListener(name, listener);
            } catch (Exception ignored) {
            }
        }
        registered.clear();
        registeredOn = null;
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
            log.debug("could not read a GC notification", e);
        }
    }

    synchronized void add(GcEvent event) {
        if (events.size() >= CAPACITY) events.removeFirst();
        events.addLast(event);
        if (event.getDurationMs() >= LONG_PAUSE_MS && eventLog != null) {
            eventLog.record("gc", event.getCollector() + " took " + event.getDurationMs() + " ms (" + event.getCause() + ")");
        }
    }

    public synchronized List<GcEvent> recent() {
        List<GcEvent> copy = new ArrayList<>(events);
        Collections.reverse(copy);
        return copy;
    }

    public synchronized GcActivity lastMinute(Double allocationRateMbPerSec) {
        long since = System.currentTimeMillis() - MINUTE_MS;
        int count = 0;
        long max = 0;
        long total = 0;
        for (GcEvent event : events) {
            if (event.getTimestamp() < since) continue;
            count++;
            max = Math.max(max, event.getDurationMs());
            total += event.getDurationMs();
        }
        return new GcActivity(count, max, total, allocationRateMbPerSec);
    }

    private double totalMb(Map<String, MemoryUsage> usage) {
        long bytes = 0;
        for (String pool : heapPools) {
            MemoryUsage u = usage.get(pool);
            if (u != null) bytes += u.getUsed();
        }
        return Math.round(bytes / 1024.0 / 1024.0 * 10.0) / 10.0;
    }
}
