package com.fischer.heimdall.errors;

import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.runtime.ConfigResource;
import com.fischer.heimdall.stats.RateWindow;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import lombok.RequiredArgsConstructor;
import org.jboss.logmanager.LogContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.WeakHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;

@ApplicationScoped
@RequiredArgsConstructor
public class ErrorRegistry {
    static final int MAX_GROUPS = 200;
    static final int MAX_TRACES = 20;
    static final int MAX_FRAMES = 40;
    private static final int MAX_MESSAGE = 500;

    private static final String[] FRAMEWORK = {
            "java.", "javax.", "jakarta.", "jdk.", "sun.", "com.sun.", "io.quarkus.", "io.vertx.", "io.netty.",
            "io.smallrye.", "org.jboss.", "org.hibernate.", "org.eclipse.", "com.fasterxml.", "com.fischer.heimdall.",
            "kotlin.", "scala.", "org.apache."
    };

    private final HeimdallSettings settings;

    private final EventLog events;

    private final AtomicLong ids = new AtomicLong();

    private final AtomicLong version = new AtomicLong();

    private final LinkedHashMap<String, Group> groups = new LinkedHashMap<>(64, 0.75f, true);

    private final Map<Throwable, Group> seen = Collections.synchronizedMap(new WeakHashMap<>());
    private final Handler logHandler = new ErrorLogHandler();
    private volatile boolean installed;

    void onStart(@Observes StartupEvent event) {
        if (settings.isEnabled()) {
            LogContext.getLogContext().getLogger("").addHandler(logHandler);
            installed = true;
        }
    }

    void onStop(@Observes ShutdownEvent event) {
        if (installed) LogContext.getLogContext().getLogger("").removeHandler(logHandler);
    }

    public void record(Throwable failure, Source source, String traceId) {
        if (failure == null) return;
        Group group = seen.get(failure);
        if (group == null) {
            String type = failure.getClass().getName();
            String location = location(failure.getStackTrace());
            group = groupFor("error", type, location, failure);
            Group previous = seen.putIfAbsent(failure, group);
            if (previous != null) group = previous;
            else group.occurred(message(failure));
        }
        group.seenIn(source, traceId);
        version.incrementAndGet();
    }

    public long version() {
        return version.get();
    }

    public void recordWarning(String type, String location, String message, String traceId) {
        Group group = groupFor("warning", type, location == null ? "(unknown)" : location, null);
        group.occurred(message == null ? null : ConfigResource.maskInline(message));
        group.seenIn(Source.TRACE, traceId);
        version.incrementAndGet();
    }

    public void recordStatus(int status, String route, String traceId) {
        Group group = groupFor("error", "HTTP " + status, route == null ? "(unknown route)" : route, null);
        group.occurred(null);
        group.seenIn(Source.TRACE, traceId);
        version.incrementAndGet();
    }

    private Group groupFor(String kind, String type, String location, Throwable sample) {
        String key = kind + ':' + type + '@' + location;
        Group created = null;
        synchronized (groups) {
            Group group = groups.get(key);
            if (group != null) return group;
            if (groups.size() >= MAX_GROUPS) {
                var eldest = groups.entrySet().iterator();
                eldest.next();
                eldest.remove();
            }
            created = new Group("e" + ids.incrementAndGet(), kind, type, location, stack(sample));
            groups.put(key, created);
        }
        events.record("error", "new " + kind + ": " + simpleName(type) + " at " + location);
        return created;
    }

    public List<ErrorGroup> list() {
        List<Group> all;
        synchronized (groups) {
            all = new ArrayList<>(groups.values());
        }
        return all.stream().map(Group::view)
                .sorted(Comparator.comparingLong(ErrorGroup::getLastSeen).reversed())
                .toList();
    }

    public void clear() {
        synchronized (groups) {
            groups.clear();
        }
        seen.clear();
        version.incrementAndGet();
    }

    static String location(StackTraceElement[] frames) {
        if (frames == null || frames.length == 0) return "(no stack)";
        for (StackTraceElement frame : frames) {
            if (!isFramework(frame.getClassName())) return frame(frame);
        }
        return frame(frames[0]);
    }

    private static boolean isFramework(String className) {
        for (String prefix : FRAMEWORK) {
            if (className.startsWith(prefix)) return true;
        }

        return className.contains("_Subclass") || className.contains("_ClientProxy");
    }

    private static String frame(StackTraceElement frame) {
        return frame.getClassName() + '.' + frame.getMethodName()
                + (frame.getLineNumber() > 0 ? ":" + frame.getLineNumber() : "");
    }

    private static List<String> stack(Throwable t) {
        if (t == null) return List.of();
        List<String> frames = new ArrayList<>();
        for (StackTraceElement frame : t.getStackTrace()) {
            if (frames.size() >= MAX_FRAMES) break;
            frames.add(frame.toString());
        }
        Throwable cause = t.getCause();
        if (cause != null && cause != t) frames.add("caused by " + cause.getClass().getName());
        return List.copyOf(frames);
    }

    private static String message(Throwable t) {
        String message = t.getMessage();
        if (message == null) return null;
        String masked = ConfigResource.maskInline(message);
        return masked.length() > MAX_MESSAGE ? masked.substring(0, MAX_MESSAGE) + "…" : masked;
    }

    private static String simpleName(String type) {
        return type.substring(type.lastIndexOf('.') + 1);
    }

    public enum Source {
        TRACE, METHOD, LOG;

        String key() {
            return name().toLowerCase();
        }
    }

    static final class Group {
        final String id;
        final String kind;
        final String type;
        final String location;
        final List<String> stack;
        final long firstSeen = System.currentTimeMillis();
        final RateWindow window = new RateWindow();
        final Set<String> sources = new TreeSet<>();
        final ArrayList<String> traceIds = new ArrayList<>();
        long count;
        long lastSeen;
        String message;

        Group(String id, String kind, String type, String location, List<String> stack) {
            this.id = id;
            this.kind = kind;
            this.type = type;
            this.location = location;
            this.stack = stack;
        }

        synchronized void occurred(String latestMessage) {
            count++;
            lastSeen = System.currentTimeMillis();
            if (latestMessage != null) message = latestMessage;
            window.record(true);
        }

        synchronized void seenIn(Source source, String traceId) {
            sources.add(source.key());
            if (traceId != null && !traceIds.contains(traceId)) {
                if (traceIds.size() >= MAX_TRACES) traceIds.remove(0);
                traceIds.add(traceId);
            }
        }

        synchronized ErrorGroup view() {
            return new ErrorGroup(id, kind, type, location, message, count, window.rate().errors(), firstSeen, lastSeen,
                    Set.copyOf(sources), List.copyOf(traceIds), stack);
        }
    }

    private final class ErrorLogHandler extends Handler {
        @Override
        public void publish(LogRecord record) {
            try {
                if (record.getThrown() == null || record.getLevel().intValue() < Level.SEVERE.intValue()) return;
                String logger = record.getLoggerName();
                if (logger != null && logger.startsWith("com.fischer.heimdall.")) return;
                record(record.getThrown(), Source.LOG, null);
            } catch (RuntimeException ignored) {
            }
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    }
}
