package com.fischer.heimdall.live;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fischer.heimdall.alerts.AlertsResource;
import com.fischer.heimdall.beans.MethodStatsRegistry;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.endpoints.EndpointStatsRegistry;
import com.fischer.heimdall.errors.ErrorRegistry;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.history.MetricsHistory;
import com.fischer.heimdall.history.MetricsSnapshot;
import com.fischer.heimdall.tracing.TraceRegistry;
import io.quarkus.scheduler.Scheduled;
import io.quarkus.websockets.next.OpenConnections;
import io.quarkus.websockets.next.WebSocketConnection;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * Pushes to the live socket's clients what each of them subscribed to. Every send is
 * fire and forget: a slow browser never holds up a collection. Data is only computed
 * when someone subscribed to it.
 */
@ApplicationScoped
public class LiveHub {

    private static final Logger LOG = Logger.getLogger(LiveHub.class);
    // traces per push: a burst of requests must not become a burst of megabytes
    static final int MAX_TRACES_PER_PUSH = 50;

    public enum Channel {
        METRICS, ALERTS, EVENTS, TRACES, ERRORS, ENDPOINTS, BEANS;

        String key() {
            return name().toLowerCase();
        }

        static Channel of(String key) {
            for (Channel c : values()) {
                if (c.key().equals(key)) return c;
            }
            return null;
        }
    }

    @Inject
    OpenConnections connections;
    @Inject
    ObjectMapper mapper;
    @Inject
    HeimdallSettings settings;
    @Inject
    MetricsHistory history;
    @Inject
    AlertsResource alerts;
    @Inject
    EventLog events;
    @Inject
    TraceRegistry traces;
    @Inject
    ErrorRegistry errors;
    @Inject
    EndpointStatsRegistry endpoints;
    @Inject
    MethodStatsRegistry methods;

    private final Map<String, Set<Channel>> subscriptions = new ConcurrentHashMap<>();
    private long traceCursor = -1;
    private long eventCursor = -1;
    private long errorsVersion = -1;
    private String alertsSignature;

    /** Replaces the connection's channels and sends the current state of the new ones. */
    public void subscribe(WebSocketConnection connection, List<String> keys) {
        Set<Channel> wanted = EnumSet.noneOf(Channel.class);
        if (keys != null) {
            for (String key : keys) {
                Channel channel = Channel.of(key);
                if (channel != null) wanted.add(channel);
            }
        }
        Set<Channel> before = subscriptions.put(connection.id(), wanted);
        for (Channel channel : wanted) {
            if (before != null && before.contains(channel)) continue;
            Object state = initialState(channel);
            if (state != null) send(connection, new LiveMessage(channel.key(), true, state));
        }
    }

    public void forget(String connectionId) {
        subscriptions.remove(connectionId);
    }

    private Object initialState(Channel channel) {
        return switch (channel) {
            case METRICS -> history.getAll();
            case ALERTS -> alerts.alerts();
            case EVENTS -> events.since(0);
            case TRACES -> traces.getAll();
            case ERRORS -> errors.list();
            case ENDPOINTS -> endpointStats();
            case BEANS -> beans();
        };
    }

    // the same shape as GET /heimdall/api/endpoints/stats
    private Map<String, Object> endpointStats() {
        return Map.of("endpoints", endpoints.snapshot());
    }

    private Map<String, Object> beans() {
        return Map.of("slowThresholdMs", methods.getSlowThresholdMs(), "beans", methods.snapshot());
    }

    /** With each metrics collection. */
    public void collected(MetricsSnapshot snapshot) {
        if (subscriptions.isEmpty()) return;
        publish(Channel.METRICS, () -> snapshot);
        publish(Channel.ENDPOINTS, this::endpointStats);
        publish(Channel.BEANS, this::beans);
        if (wanted(Channel.ALERTS)) {
            Map<String, Object> view = alerts.alerts();
            String signature = signature(view);
            if (!signature.equals(alertsSignature)) {
                alertsSignature = signature;
                publish(Channel.ALERTS, () -> view);
            }
        }
        if (wanted(Channel.ERRORS) && errors.version() != errorsVersion) {
            errorsVersion = errors.version();
            publish(Channel.ERRORS, errors::list);
        }
    }

    /** New traces and events, batched once a second. */
    @Scheduled(every = "1s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void flush() {
        if (!settings.isEnabled()) return;
        long traceNow = traces.cursor();
        if (traceCursor >= 0 && traceNow != traceCursor && wanted(Channel.TRACES)) {
            List<?> fresh = traces.since(traceCursor);
            List<?> batch = fresh.size() > MAX_TRACES_PER_PUSH ? fresh.subList(fresh.size() - MAX_TRACES_PER_PUSH, fresh.size()) : fresh;
            publish(Channel.TRACES, () -> batch);
        }
        traceCursor = traceNow;
        long eventNow = events.cursor();
        if (eventCursor >= 0 && eventNow != eventCursor && wanted(Channel.EVENTS)) {
            long from = eventCursor;
            publish(Channel.EVENTS, () -> events.after(from));
        }
        eventCursor = eventNow;
    }

    private boolean wanted(Channel channel) {
        for (Set<Channel> channels : subscriptions.values()) {
            if (channels.contains(channel)) return true;
        }
        return false;
    }

    private void publish(Channel channel, Supplier<Object> data) {
        if (!wanted(channel)) return;
        String text;
        try {
            text = mapper.writeValueAsString(new LiveMessage(channel.key(), false, data.get()));
        } catch (Exception e) {
            LOG.debugf(e, "could not encode %s for the live socket", channel);
            return;
        }
        for (WebSocketConnection connection : connections.findByEndpointId(LiveSocket.ENDPOINT_ID)) {
            Set<Channel> channels = subscriptions.get(connection.id());
            if (channels != null && channels.contains(channel)) sendText(connection, text);
        }
    }

    private void send(WebSocketConnection connection, LiveMessage message) {
        try {
            sendText(connection, mapper.writeValueAsString(message));
        } catch (Exception e) {
            LOG.debugf(e, "could not encode %s for the live socket", message.channel());
        }
    }

    private static void sendText(WebSocketConnection connection, String text) {
        connection.sendText(text).subscribe().with(
                ignored -> {},
                // a client that went away mid-send is normal, not an error
                failure -> LOG.debugf(failure, "could not push to a dashboard"));
    }

    @SuppressWarnings("unchecked")
    private static String signature(Map<String, Object> view) {
        StringBuilder sb = new StringBuilder();
        for (Object a : (List<Object>) view.getOrDefault("active", List.of())) {
            if (a instanceof com.fischer.heimdall.alerts.Alert alert) {
                sb.append(alert.id()).append(alert.status()).append(';');
            }
        }
        sb.append('|').append(((List<?>) view.getOrDefault("history", List.of())).size());
        sb.append('|').append(Objects.toString(view.get("enabled")));
        return sb.toString();
    }
}
