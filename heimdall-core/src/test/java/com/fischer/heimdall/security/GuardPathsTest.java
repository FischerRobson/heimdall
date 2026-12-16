package com.fischer.heimdall.security;

import org.junit.jupiter.api.Test;

import static com.fischer.heimdall.security.HeimdallGuard.canonicalPath;
import static com.fischer.heimdall.security.HeimdallGuard.crossOrigin;
import static com.fischer.heimdall.security.HeimdallGuard.isHeimdall;
import static org.junit.jupiter.api.Assertions.*;

class GuardPathsTest {

    @Test
    void pathIsTakenAsRoutesMatchIt() {
        assertEquals("/heimdall/api/metrics", canonicalPath("/heimdall/api/metrics", null));
        assertEquals("/heimdall/api/metrics", canonicalPath("/app/heimdall/api/metrics", "/app"));
        assertEquals("/heimdall/api/metrics", canonicalPath("/app/heimdall/api/metrics", "/app/"));
        assertEquals("/heimdall/api/metrics", canonicalPath("/heimdall;a=b/api;c/metrics;d", null));
        assertEquals("/heimdall/api/metrics", canonicalPath("/heimdall//api///metrics", null));
        assertEquals("/application/x", canonicalPath("/application/x", "/app"));
        assertEquals("/", canonicalPath(null, null));
    }

    @Test
    void heimdallPaths() {
        assertTrue(isHeimdall("/heimdall"));
        assertTrue(isHeimdall("/heimdall/api/x"));
        assertFalse(isHeimdall("/heimdallx/api"));
        assertFalse(isHeimdall("/orders"));
    }

    @Test
    void origins() {
        assertFalse(crossOrigin(null, "localhost:8080"));
        assertFalse(crossOrigin("http://localhost:8080", "localhost:8080"));
        assertFalse(crossOrigin("https://ops.example.com", "ops.example.com"));
        assertFalse(crossOrigin("https://ops.example.com", "ops.example.com:443"));
        assertTrue(crossOrigin("http://localhost:3000", "localhost:8080"));
        assertTrue(crossOrigin("https://evil.example", "ops.example.com"));
        assertTrue(crossOrigin("null", "localhost:8080"));
        assertTrue(crossOrigin("::not a uri::", "localhost:8080"));
    }

    @Test
    void throttleBlocksOneAddressForAMinute() {
        java.util.concurrent.atomic.AtomicLong now = new java.util.concurrent.atomic.AtomicLong(0);
        LoginThrottle throttle = new LoginThrottle(now::get);
        for (int i = 0; i < LoginThrottle.MAX_FAILURES_PER_MINUTE; i++) {
            assertFalse(throttle.blocked("10.0.0.1"));
            throttle.failed("10.0.0.1");
        }
        assertTrue(throttle.blocked("10.0.0.1"));
        assertFalse(throttle.blocked("10.0.0.2"), "other addresses can still log in");

        now.addAndGet(60_001);
        assertFalse(throttle.blocked("10.0.0.1"), "the next minute starts clean");
    }

    @Test
    void throttleMemoryIsBounded() {
        LoginThrottle throttle = new LoginThrottle();
        for (int i = 0; i < LoginThrottle.MAX_CLIENTS + 10; i++) throttle.failed("client-" + i);
        throttle.failed("last");
        assertFalse(throttle.blocked("last"));
    }
}
