package com.fischer.heimdall.spring;

import com.fischer.heimdall.history.MetricsSnapshot;
import com.fischer.heimdall.live.LiveMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.ConcurrentWebSocketSessionDecorator;
import org.springframework.web.socket.handler.TextWebSocketHandler;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/**
 * /heimdall/ws/live, the same protocol as in Quarkus: the page sends {"subscribe": [...]},
 * gets each channel's current state, then the updates. Here: metrics, traces, endpoints and
 * beans; the other channels answer with an empty state.
 */
public class LiveSocketHandler extends TextWebSocketHandler {

    private static final Set<String> CHANNELS = Set.of("metrics", "alerts", "events", "traces", "errors", "endpoints", "beans");

    private final HeimdallState state;
    private final JsonMapper mapper;
    private final Map<String, WebSocketSession> sessions = new ConcurrentHashMap<>();
    private final Map<String, Set<String>> subscriptions = new ConcurrentHashMap<>();
    // the traces already sent: only the new ones go out with each collection
    private volatile long tracesCursor;

    LiveSocketHandler(HeimdallState state, JsonMapper mapper) {
        this.state = state;
        this.mapper = mapper;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) {
        sessions.put(session.getId(), new ConcurrentWebSocketSessionDecorator(session, 5_000, 512 * 1024));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) {
        sessions.remove(session.getId());
        subscriptions.remove(session.getId());
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) {
        Set<String> wanted = new HashSet<>();
        try {
            JsonNode subscribe = mapper.readTree(message.getPayload()).path("subscribe");
            for (JsonNode key : subscribe) if (CHANNELS.contains(key.asString())) wanted.add(key.asString());
        } catch (RuntimeException e) {
            return;
        }
        Set<String> before = subscriptions.put(session.getId(), wanted);
        WebSocketSession target = sessions.get(session.getId());
        if (target == null) return;
        for (String channel : wanted) {
            if (before != null && before.contains(channel)) continue;
            send(target, new LiveMessage(channel, true, initialState(channel)));
        }
    }

    private Object initialState(String channel) {
        return switch (channel) {
            case "metrics" -> state.history.getAll();
            case "traces" -> state.traces.getAll();
            case "endpoints" -> endpoints();
            case "beans" -> beans();
            default -> List.of();
        };
    }

    private Map<String, Object> endpoints() {
        return Map.of("endpoints", state.endpoints.snapshot());
    }

    private Map<String, Object> beans() {
        return Map.of("slowThresholdMs", state.methods.getSlowThresholdMs(), "beans", state.methods.snapshot());
    }

    void collected(MetricsSnapshot snapshot) {
        publish("metrics", () -> snapshot);
        long cursor = tracesCursor;
        tracesCursor = state.traces.cursor();
        if (state.traces.cursor() != cursor) publish("traces", () -> state.traces.since(cursor));
        publish("endpoints", this::endpoints);
        publish("beans", this::beans);
    }

    private void publish(String channel, Supplier<Object> data) {
        String text = null;
        for (var entry : subscriptions.entrySet()) {
            if (!entry.getValue().contains(channel)) continue;
            WebSocketSession session = sessions.get(entry.getKey());
            if (session == null) continue;
            if (text == null) text = mapper.writeValueAsString(new LiveMessage(channel, false, data.get()));
            try {
                session.sendMessage(new TextMessage(text));
            } catch (IOException | IllegalStateException ignored) {
                // closed meanwhile: afterConnectionClosed cleans up
            }
        }
    }

    private void send(WebSocketSession session, LiveMessage message) {
        try {
            session.sendMessage(new TextMessage(mapper.writeValueAsString(message)));
        } catch (IOException | IllegalStateException ignored) {
            // closed meanwhile
        }
    }
}
