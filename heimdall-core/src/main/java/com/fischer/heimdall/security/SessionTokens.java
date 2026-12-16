package com.fischer.heimdall.security;

import com.fischer.heimdall.config.HeimdallSettings;
import jakarta.enterprise.context.ApplicationScoped;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;

/**
 * The access token and the session cookie derived from it.
 *
 * The cookie holds an HMAC of the token rather than the token itself, so a leaked
 * cookie doesn't reveal the configured secret. Changing the token invalidates every
 * session. All comparisons are constant-time.
 */
@ApplicationScoped
public class SessionTokens {

    public static final String COOKIE = "heimdall_session";

    private final Optional<byte[]> token;
    private final Optional<String> session;

    public SessionTokens(HeimdallSettings settings) {
        this.token = settings.authToken().map(t -> t.getBytes(StandardCharsets.UTF_8));
        this.session = token.map(SessionTokens::hmac);
    }

    /** False when no token is configured: no login at all. */
    public boolean required() {
        return token.isPresent();
    }

    public boolean matchesToken(String candidate) {
        return candidate != null && token
                .map(t -> MessageDigest.isEqual(t, candidate.getBytes(StandardCharsets.UTF_8)))
                .orElse(false);
    }

    public boolean matchesSession(String candidate) {
        return candidate != null && session
                .map(s -> MessageDigest.isEqual(s.getBytes(StandardCharsets.UTF_8),
                        candidate.getBytes(StandardCharsets.UTF_8)))
                .orElse(false);
    }

    /** The cookie value for a successful login. */
    public String sessionValue() {
        return session.orElseThrow();
    }

    private static String hmac(byte[] key) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal("heimdall-session".getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("HmacSHA256 unavailable", e);
        }
    }
}
