package com.fischer.heimdall.security;

import com.fischer.heimdall.config.HeimdallSettings;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.LongSupplier;

/**
 * The access token and the dashboard sessions opened with it.
 *
 * A login creates a random session id (256 bits) kept in memory with its expiry
 * ({@code heimdall.auth.session-ttl}, 12 hours by default). The cookie carries only
 * that id: it says nothing about the token, logging out ends it on the server, and a
 * restart ends every session. At most {@value #MAX_SESSIONS} live at once; the one
 * closest to expiring makes room for a new one.
 */
@ApplicationScoped
public class SessionTokens {

    public static final String COOKIE = "heimdall_session";
    static final int MAX_SESSIONS = 1000;

    private static final SecureRandom RANDOM = new SecureRandom();

    private final Optional<byte[]> token;
    private final Duration ttl;
    private final LongSupplier clock;
    // session id -> expiry, epoch millis
    private final Map<String, Long> sessions = new ConcurrentHashMap<>();

    @Inject
    public SessionTokens(HeimdallSettings settings) {
        this(settings, System::currentTimeMillis);
    }

    SessionTokens(HeimdallSettings settings, LongSupplier clock) {
        this.token = settings.authToken().map(t -> t.getBytes(StandardCharsets.UTF_8));
        this.ttl = settings.sessionTtl();
        this.clock = clock;
    }

    /** False when no token is configured: no login at all. */
    public boolean required() {
        return token.isPresent();
    }

    public Duration ttl() {
        return ttl;
    }

    public boolean matchesToken(String candidate) {
        return candidate != null && token
                .map(t -> MessageDigest.isEqual(t, candidate.getBytes(StandardCharsets.UTF_8)))
                .orElse(false);
    }

    /** A live session id (the ids are random, so looking one up reveals nothing). */
    public boolean matchesSession(String candidate) {
        if (candidate == null || !required()) return false;
        Long expiry = sessions.get(candidate);
        if (expiry == null) return false;
        if (expiry <= clock.getAsLong()) {
            sessions.remove(candidate);
            return false;
        }
        return true;
    }

    /** A new session for a successful login; its id goes in the cookie. */
    public String newSession() {
        if (!required()) throw new IllegalStateException("no token configured");
        long now = clock.getAsLong();
        if (sessions.size() >= MAX_SESSIONS) {
            sessions.values().removeIf(expiry -> expiry <= now);
            while (sessions.size() >= MAX_SESSIONS) {
                sessions.entrySet().stream()
                        .min(Map.Entry.comparingByValue())
                        .ifPresent(oldest -> sessions.remove(oldest.getKey()));
            }
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String id = HexFormat.of().formatHex(bytes);
        sessions.put(id, now + ttl.toMillis());
        return id;
    }

    /** Logout: the session stops working at once, whoever holds the cookie. */
    public void revoke(String candidate) {
        if (candidate != null) sessions.remove(candidate);
    }

    int liveSessions() {
        return sessions.size();
    }
}
