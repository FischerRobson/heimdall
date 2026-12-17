package com.fischer.heimdall.events;

import com.fischer.heimdall.health.HeimdallVersion;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

@ApplicationScoped
public class EventLog {
    static final int CAPACITY = 500;
    private static final int MAX_MESSAGE = 300;

    private final Deque<HeimdallEvent> events = new ArrayDeque<>();
    private long seq;

    @ConfigProperty(name = "quarkus.application.name")
    Optional<String> applicationName;

    @ConfigProperty(name = "quarkus.application.version")
    Optional<String> applicationVersion;

    void onStart(@Observes StartupEvent event) {
        String app = applicationName.orElse("application");
        String version = applicationVersion.orElse(null);
        record("startup", app + (version == null ? "" : " " + version) + " started (Heimdall " + HeimdallVersion.get() + ")");
    }

    public synchronized void record(String type, String message) {
        if (events.size() >= CAPACITY) events.removeFirst();
        String text = message == null ? "" : message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) + "…" : message;
        events.addLast(new HeimdallEvent(++seq, System.currentTimeMillis(), type, text));
    }

    public synchronized List<HeimdallEvent> since(long since) {
        List<HeimdallEvent> result = new ArrayList<>();
        for (HeimdallEvent e : events) {
            if (e.getTimestamp() > since) result.add(e);
        }
        return result;
    }

    public synchronized long cursor() {
        return seq;
    }

    public synchronized List<HeimdallEvent> after(long cursor) {
        List<HeimdallEvent> result = new ArrayList<>();
        for (HeimdallEvent e : events) {
            if (e.getSeq() > cursor) result.add(e);
        }
        return result;
    }

    public synchronized void clear() {
        events.clear();
    }
}
