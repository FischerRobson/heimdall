package com.fischer.heimdall.spring;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * /heimdall/** with heimdall.auth.token (admin) and/or .read-token: a Bearer header, or the
 * session cookie POST /heimdall/api/auth/login sets (the browser's WebSocket can't send
 * headers). The dashboard's files and the login itself stay open; the API and the socket
 * don't. GETs need a read session; everything else an admin one. Without tokens it's open
 * (a warning at startup), like Quarkus' heimdall.auth.token.
 */
public class HeimdallGuardFilter extends OncePerRequestFilter {

    static final String COOKIE = "heimdall_session";
    static final String ROLE_ATTRIBUTE = "heimdall.role";
    static final Duration TTL = Duration.ofHours(12);

    private final String adminToken;
    private final String readToken;
    private final SecureRandom random = new SecureRandom();
    private final Map<String, Session> sessions = new ConcurrentHashMap<>();

    record Session(String role, long expiresAt) {}

    HeimdallGuardFilter(HeimdallProperties properties) {
        this.adminToken = blankToNull(properties.getAuth().getToken());
        this.readToken = blankToNull(properties.getAuth().getReadToken());
    }

    private static String blankToNull(String s) {
        return s == null || s.isBlank() ? null : s;
    }

    boolean required() {
        return adminToken != null || readToken != null;
    }

    /** admin, read, or null. */
    String roleForToken(String token) {
        if (token == null) return null;
        if (adminToken != null && same(token, adminToken)) return "admin";
        if (readToken != null && same(token, readToken)) return "read";
        return null;
    }

    private static boolean same(String a, String b) {
        return MessageDigest.isEqual(a.getBytes(StandardCharsets.UTF_8), b.getBytes(StandardCharsets.UTF_8));
    }

    String newSession(String role) {
        byte[] id = new byte[32];
        random.nextBytes(id);
        String key = HexFormat.of().formatHex(id);
        sessions.put(key, new Session(role, System.currentTimeMillis() + TTL.toMillis()));
        return key;
    }

    void revoke(String session) {
        if (session != null) sessions.remove(session);
    }

    String sessionRole(String session) {
        if (session == null) return null;
        Session s = sessions.get(session);
        if (s == null) return null;
        if (s.expiresAt() < System.currentTimeMillis()) {
            sessions.remove(session);
            return null;
        }
        return s.role();
    }

    static String cookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        for (Cookie c : request.getCookies()) if (COOKIE.equals(c.getName())) return c.getValue();
        return null;
    }

    /** The role of this request, or null. */
    String role(HttpServletRequest request) {
        if (!required()) return "admin";
        String header = request.getHeader("Authorization");
        if (header != null && header.regionMatches(true, 0, "Bearer ", 0, 7)) {
            String role = roleForToken(header.substring(7).trim());
            if (role != null) return role;
        }
        return sessionRole(cookie(request));
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        // the API and the live socket; the dashboard's static files are public, like in Quarkus
        return !(path.startsWith("/heimdall/api/") || path.startsWith("/heimdall/ws/"));
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        String path = request.getRequestURI().substring(request.getContextPath().length());
        if (path.equals("/heimdall/api/auth/login") || path.equals("/heimdall/api/auth/status")
                || path.equals("/heimdall/api/auth/logout")) {
            chain.doFilter(request, response);
            return;
        }
        String role = role(request);
        if (role == null) {
            deny(response, 401, "sign in to Heimdall");
            return;
        }
        boolean read = request.getMethod().equals("GET") || request.getMethod().equals("HEAD");
        if (!read && !role.equals("admin")) {
            deny(response, 403, "this session can only read");
            return;
        }
        request.setAttribute(ROLE_ATTRIBUTE, role);
        chain.doFilter(request, response);
    }

    private static void deny(HttpServletResponse response, int status, String message) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.getWriter().write("{\"message\":\"" + message + "\"}");
    }
}
