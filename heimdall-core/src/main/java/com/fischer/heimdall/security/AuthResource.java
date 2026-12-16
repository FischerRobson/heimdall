package com.fischer.heimdall.security;

import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.HttpHeaders;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.core.UriInfo;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Login for the dashboard: trades the access token for the session cookie. Public by
 * design (HeimdallGuard lets /heimdall/api/auth/ through); failures are rate-limited.
 */
@Path("/heimdall/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AuthResource {

    // failed logins allowed per minute, across all clients: enough for typos, far too
    // few to guess a token
    static final int MAX_FAILURES_PER_MINUTE = 20;

    private final SessionTokens sessionTokens;

    private final AtomicLong windowStart = new AtomicLong();
    private final AtomicInteger failures = new AtomicInteger();

    public record LoginRequest(String token) {}

    /** Whether a login is needed and whether this request already has a session. */
    @GET
    @Path("/status")
    public Map<String, Boolean> status(@Context HttpHeaders headers) {
        var cookie = headers.getCookies().get(SessionTokens.COOKIE);
        boolean authenticated = !sessionTokens.required()
                || (cookie != null && sessionTokens.matchesSession(cookie.getValue()));
        return Map.of("required", sessionTokens.required(), "authenticated", authenticated);
    }

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response login(LoginRequest request, @Context UriInfo uri) {
        if (!sessionTokens.required()) {
            return Response.noContent().build();
        }
        if (tooManyFailures()) {
            return Response.status(429).entity(Map.of("message", "too many failed logins, wait a minute")).build();
        }
        if (request == null || !sessionTokens.matchesToken(request.token())) {
            failures.incrementAndGet();
            return Response.status(401).entity(Map.of("message", "wrong token")).build();
        }
        return Response.noContent().cookie(cookie(sessionTokens.sessionValue(), uri, -1)).build();
    }

    @POST
    @Path("/logout")
    public Response logout(@Context UriInfo uri) {
        return Response.noContent().cookie(cookie("", uri, 0)).build();
    }

    private boolean tooManyFailures() {
        long now = System.currentTimeMillis();
        long start = windowStart.get();
        if (now - start > 60_000 && windowStart.compareAndSet(start, now)) {
            failures.set(0);
        }
        return failures.get() >= MAX_FAILURES_PER_MINUTE;
    }

    private static NewCookie cookie(String value, UriInfo uri, int maxAge) {
        return new NewCookie.Builder(SessionTokens.COOKIE)
                .value(value)
                .path(uri.getBaseUri().getPath() + "heimdall")
                .httpOnly(true)
                .secure("https".equalsIgnoreCase(uri.getRequestUri().getScheme()))
                .sameSite(NewCookie.SameSite.STRICT)
                .maxAge(maxAge)
                .build();
    }
}
