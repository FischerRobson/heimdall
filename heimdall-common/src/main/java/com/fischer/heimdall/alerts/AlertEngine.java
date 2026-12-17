package com.fischer.heimdall.alerts;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The alert states, fed one rule's readings at a time. No clock and no CDI: the caller
 * passes the time, which keeps the state machine testable.
 *
 * ok → pending (above the threshold) → firing (above it for the rule's duration) →
 * resolved (at or below 90% of the threshold, or the subject is gone). Pending that
 * drops back below the threshold just goes away.
 */
public final class AlertEngine {

    static final int HISTORY = 100;
    static final double RESOLVE_RATIO = 0.9;

    private final Map<String, State> active = new LinkedHashMap<>();
    private final Deque<Alert> history = new ArrayDeque<>();
    private long ids;

    /** @return the alerts that fired or resolved now */
    public synchronized List<Alert> evaluate(AlertRule rule, double threshold, long forMs,
                                             Map<String, Double> readings, long now) {
        List<Alert> changed = new ArrayList<>();
        readings.forEach((subject, value) -> {
            if (value == null || value.isNaN()) return;
            String key = rule.key() + '|' + subject;
            State state = active.get(key);
            if (value > threshold) {
                if (state == null) {
                    state = new State("a" + (++ids), rule, subject, threshold, now);
                    active.put(key, state);
                }
                state.value = value;
                state.threshold = threshold;
                if (!state.fired && now - state.startedAt >= forMs) {
                    state.fired = true;
                    state.firedAt = now;
                    changed.add(state.view("firing", 0));
                }
            } else if (state != null) {
                state.value = value;
                if (!state.fired) {
                    active.remove(key);
                } else if (value <= resolveLevel(threshold)) {
                    changed.add(resolve(key, state, now));
                }
            }
        });
        // a subject that stopped reporting (endpoint reset, pool gone) can't stay firing
        for (Iterator<Map.Entry<String, State>> it = active.entrySet().iterator(); it.hasNext(); ) {
            Map.Entry<String, State> entry = it.next();
            State state = entry.getValue();
            if (state.rule != rule || readings.containsKey(state.subject)) continue;
            it.remove();
            if (state.fired) changed.add(toHistory(state.view("gone", now)));
        }
        return changed;
    }

    /** Pending and firing, firing first. */
    public synchronized List<Alert> active() {
        List<Alert> result = new ArrayList<>();
        active.values().stream().filter(s -> s.fired).forEach(s -> result.add(s.view("firing", 0)));
        active.values().stream().filter(s -> !s.fired).forEach(s -> result.add(s.view("pending", 0)));
        return result;
    }

    /** Newest first. */
    public synchronized List<Alert> history() {
        List<Alert> result = new ArrayList<>(history);
        java.util.Collections.reverse(result);
        return result;
    }

    public synchronized void clearHistory() {
        history.clear();
    }

    static double resolveLevel(double threshold) {
        return threshold > 0 ? threshold * RESOLVE_RATIO : threshold;
    }

    private Alert resolve(String key, State state, long now) {
        active.remove(key);
        return toHistory(state.view("resolved", now));
    }

    private Alert toHistory(Alert alert) {
        if (history.size() >= HISTORY) history.removeFirst();
        history.addLast(alert);
        return alert;
    }

    private static final class State {
        final String id;
        final AlertRule rule;
        final String subject;
        final long startedAt;
        double threshold;
        double value;
        boolean fired;
        long firedAt;

        State(String id, AlertRule rule, String subject, double threshold, long startedAt) {
            this.id = id;
            this.rule = rule;
            this.subject = subject;
            this.threshold = threshold;
            this.startedAt = startedAt;
        }

        Alert view(String status, long resolvedAt) {
            String what = rule.description() + (subject.isEmpty() ? "" : " of " + subject);
            String message = switch (status) {
                case "resolved" -> what + " back to " + format(value) + rule.unit();
                // the endpoint went quiet or the pool disappeared
                case "gone" -> what + " no longer reported";
                default -> what + " is " + format(value) + rule.unit() + " (threshold " + format(threshold) + rule.unit() + ")";
            };
            if ("gone".equals(status)) status = "resolved";
            return new Alert(id, rule.key(), subject, status, value, threshold, rule.unit().trim(), message,
                    startedAt, firedAt, resolvedAt);
        }
    }

    static String format(double value) {
        return value == Math.rint(value) && Math.abs(value) < 1e15
                ? String.valueOf((long) value)
                : String.valueOf(Math.round(value * 10) / 10.0);
    }
}
