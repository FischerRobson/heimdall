package com.fischer.heimdall.events;

import com.fischer.heimdall.health.HeimdallVersion;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.ConfigProvider;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** The latest events, oldest first, for markers on the charts. */
@ApplicationScoped
public class EventLog {

    static final int CAPACITY = 500;
    private static final int MAX_MESSAGE = 300;

    private final Deque<HeimdallEvent> events = new ArrayDeque<>();
    private long seq;

    void onStart(@Observes StartupEvent event) {
        var config = ConfigProvider.getConfig();
        String app = config.getOptionalValue("quarkus.application.name", String.class).orElse("application");
        String version = config.getOptionalValue("quarkus.application.version", String.class).orElse(null);
        record("startup", app + (version == null ? "" : " " + version) + " started (Heimdall " + HeimdallVersion.get() + ")");
    }

    public synchronized void record(String type, String message) {
        if (events.size() >= CAPACITY) events.removeFirst();
        String text = message == null ? "" : message.length() > MAX_MESSAGE ? message.substring(0, MAX_MESSAGE) + "…" : message;
        events.addLast(new HeimdallEvent(++seq, System.currentTimeMillis(), type, text));
    }

    /** @param since only events after this time (ms), 0 for all */
    public synchronized List<HeimdallEvent> since(long since) {
        List<HeimdallEvent> result = new ArrayList<>();
        for (HeimdallEvent e : events) {
            if (e.timestamp() > since) result.add(e);
        }
        return result;
    }

    public synchronized long cursor() {
        return seq;
    }

    /** Events after the one numbered {@code cursor}, oldest first. */
    public synchronized List<HeimdallEvent> after(long cursor) {
        List<HeimdallEvent> result = new ArrayList<>();
        for (HeimdallEvent e : events) {
            if (e.seq() > cursor) result.add(e);
        }
        return result;
    }

    public synchronized void clear() {
        events.clear();
    }
}
