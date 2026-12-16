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

    private final Optional<byte[]> adminToken;
    private final Optional<byte[]> readToken;
    private final Duration ttl;
    private final LongSupplier clock;
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    private record Session(long expiresAt, Role role) {}

    @Inject
    public SessionTokens(HeimdallSettings settings) {
        this(settings, System::currentTimeMillis);
    }

    SessionTokens(HeimdallSettings settings, LongSupplier clock) {
        this.adminToken = settings.authToken().map(t -> t.getBytes(StandardCharsets.UTF_8));
        this.readToken = settings.readToken().map(t -> t.getBytes(StandardCharsets.UTF_8));
        this.ttl = settings.sessionTtl();
        this.clock = clock;
    }

    /** False when no token is configured: no login at all, everyone is admin. */
    public boolean required() {
        return adminToken.isPresent() || readToken.isPresent();
    }

    public Duration ttl() {
        return ttl;
    }

    /** The role a token grants, if it is one of the configured tokens. */
    public Optional<Role> roleForToken(String candidate) {
        if (candidate == null) return Optional.empty();
        byte[] bytes = candidate.getBytes(StandardCharsets.UTF_8);
        // both compared every time, in constant time: no telling which one is set
        boolean admin = adminToken.map(t -> MessageDigest.isEqual(t, bytes)).orElse(false);
        boolean read = readToken.map(t -> MessageDigest.isEqual(t, bytes)).orElse(false);
        return admin ? Optional.of(Role.ADMIN) : read ? Optional.of(Role.READ) : Optional.empty();
    }

    public boolean matchesToken(String candidate) {
        return roleForToken(candidate).isPresent();
    }

    /** The role of a live session (the ids are random, so looking one up reveals nothing). */
    public Optional<Role> sessionRole(String candidate) {
        if (candidate == null || !required()) return Optional.empty();
        Session session = sessions.get(candidate);
        if (session == null) return Optional.empty();
        if (session.expiresAt() <= clock.getAsLong()) {
            sessions.remove(candidate);
            return Optional.empty();
        }
        return Optional.of(session.role());
    }

    public boolean matchesSession(String candidate) {
        return sessionRole(candidate).isPresent();
    }

    public String newSession() {
        return newSession(Role.ADMIN);
    }

    /** A new session for a successful login; its id goes in the cookie. */
    public String newSession(Role role) {
        if (!required()) throw new IllegalStateException("no token configured");
        long now = clock.getAsLong();
        if (sessions.size() >= MAX_SESSIONS) {
            sessions.values().removeIf(s -> s.expiresAt() <= now);
            while (sessions.size() >= MAX_SESSIONS) {
                sessions.entrySet().stream()
                        .min(Map.Entry.comparingByValue(java.util.Comparator.comparingLong(Session::expiresAt)))
                        .ifPresent(oldest -> sessions.remove(oldest.getKey()));
            }
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String id = HexFormat.of().formatHex(bytes);
        sessions.put(id, new Session(now + ttl.toMillis(), role));
        return id;
    }

    /** Logout: the session stops working at once, whoever holds the cookie. */
    public void revoke(String candidate) {
        if (candidate != null) sessions.remove(candidate);
    }

    /** A short, stable name for a session in the audit log; never the id itself. */
    public static String sessionLabel(String id) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(id.getBytes(StandardCharsets.UTF_8));
            return "session " + HexFormat.of().formatHex(hash, 0, 4);
        } catch (java.security.NoSuchAlgorithmException e) {
            return "session";
        }
    }

    int liveSessions() {
        return sessions.size();
    }
}
