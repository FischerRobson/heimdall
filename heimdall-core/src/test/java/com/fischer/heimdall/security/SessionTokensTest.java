package com.fischer.heimdall.security;

import com.fischer.heimdall.config.HeimdallSettings;
import io.quarkus.runtime.LaunchMode;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class SessionTokensTest {

    private final AtomicLong now = new AtomicLong(1_000_000);

    private SessionTokens tokens(Map<String, String> config) {
        HeimdallSettings settings = new HeimdallSettings(new SmallRyeConfigBuilder()
                .withSources(new PropertiesConfigSource(config, "test", 500)).build(), LaunchMode.TEST);
        return new SessionTokens(settings, now::get);
    }

    private SessionTokens tokens() {
        Map<String, String> config = new HashMap<>();
        config.put("heimdall.auth.token", "the-token");
        config.put("heimdall.auth.session-ttl", "30m");
        return tokens(config);
    }

    @Test
    void sessionIsRandomAndUnrelatedToTheToken() {
        SessionTokens tokens = tokens();
        String a = tokens.newSession();
        String b = tokens.newSession();
        assertNotEquals(a, b);
        assertEquals(64, a.length());
        assertFalse(a.contains("the-token"));
        assertTrue(tokens.matchesSession(a));
        assertTrue(tokens.matchesSession(b));
        assertFalse(tokens.matchesSession("the-token"));
    }

    @Test
    void sessionExpires() {
        SessionTokens tokens = tokens();
        assertEquals(Duration.ofMinutes(30), tokens.ttl());
        String id = tokens.newSession();
        now.addAndGet(Duration.ofMinutes(29).toMillis());
        assertTrue(tokens.matchesSession(id));
        now.addAndGet(Duration.ofMinutes(2).toMillis());
        assertFalse(tokens.matchesSession(id));
        assertEquals(0, tokens.liveSessions(), "an expired session is forgotten");
    }

    @Test
    void logoutRevokesOnTheServer() {
        SessionTokens tokens = tokens();
        String id = tokens.newSession();
        tokens.revoke(id);
        assertFalse(tokens.matchesSession(id));
    }

    @Test
    void sessionsAreBounded() {
        SessionTokens tokens = tokens();
        String first = tokens.newSession();
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < SessionTokens.MAX_SESSIONS; i++) {
            now.incrementAndGet();
            ids.add(tokens.newSession());
        }
        assertEquals(SessionTokens.MAX_SESSIONS, tokens.liveSessions());
        assertFalse(tokens.matchesSession(first), "the oldest made room");
    }

    @Test
    void noTokenNoSessions() {
        SessionTokens tokens = tokens(Map.of());
        assertFalse(tokens.required());
        assertFalse(tokens.matchesSession("anything"));
        assertThrows(IllegalStateException.class, tokens::newSession);
    }

    @Test
    void ttlDefaultsToTwelveHours() {
        assertEquals(Duration.ofHours(12), tokens(Map.of("heimdall.auth.token", "x")).ttl());
    }
}
