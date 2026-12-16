package com.fischer.heimdall.security;

import jakarta.enterprise.context.ApplicationScoped;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Wrong tokens allowed per minute, across all clients and both ways of sending one
 * (the login form and the Authorization header): enough for typos, far too few to
 * guess a token. Past the limit every token attempt gets 429 until the minute ends —
 * the session cookie keeps working, so people already logged in are not locked out.
 */
@ApplicationScoped
public class LoginThrottle {

    static final int MAX_FAILURES_PER_MINUTE = 20;
    private static final long WINDOW_MS = 60_000;

    private final AtomicLong windowStart = new AtomicLong();
    private final AtomicInteger failures = new AtomicInteger();

    public boolean blocked() {
        long now = System.currentTimeMillis();
        long start = windowStart.get();
        if (now - start > WINDOW_MS && windowStart.compareAndSet(start, now)) {
            failures.set(0);
        }
        return failures.get() >= MAX_FAILURES_PER_MINUTE;
    }

    public void failed() {
        failures.incrementAndGet();
    }
}
