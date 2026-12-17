package com.fischer.heimdall.security;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

@ApplicationScoped
public class LoginThrottle {
    static final int MAX_FAILURES_PER_MINUTE = 20;
    static final int MAX_CLIENTS = 10_000;
    private static final long WINDOW_MS = 60_000;

    private record Window(long start, int failures) {}

    private final Map<String, Window> windows = new ConcurrentHashMap<>();
    private final LongSupplier clock;

    public LoginThrottle() {
        this(System::currentTimeMillis);
    }

    LoginThrottle(LongSupplier clock) {
        this.clock = clock;
    }

    public boolean blocked(String client) {
        Window window = windows.get(key(client));
        return window != null && clock.getAsLong() - window.start() < WINDOW_MS
                && window.failures() >= MAX_FAILURES_PER_MINUTE;
    }

    public void failed(String client) {
        long now = clock.getAsLong();
        if (windows.size() >= MAX_CLIENTS) {
            windows.values().removeIf(w -> now - w.start() >= WINDOW_MS);
            if (windows.size() >= MAX_CLIENTS) windows.clear();
        }
        windows.compute(key(client), (k, w) -> w == null || now - w.start() >= WINDOW_MS
                ? new Window(now, 1)
                : new Window(w.start(), w.failures() + 1));
    }

    private static String key(String client) {
        return client == null ? "?" : client;
    }
}
