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
import io.vertx.core.http.HttpServerRequest;
import lombok.RequiredArgsConstructor;

import java.util.Map;
import java.util.Optional;

/**
 * Login for the dashboard: trades the access token for a session cookie (see
 * {@link SessionTokens}); logout ends the session on the server. Public by
 * design (HeimdallGuard lets /heimdall/api/auth/ through); failures are rate-limited.
 */
@Path("/heimdall/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AuthResource {

    private final SessionTokens sessionTokens;
    private final LoginThrottle throttle;
    private final com.fischer.heimdall.config.HeimdallSettings settings;

    public record LoginRequest(String token) {}

    /** Whether a login is needed and whether this request already has a session. */
    @GET
    @Path("/status")
    public Map<String, Object> status(@Context HttpHeaders headers, @Context io.vertx.ext.web.RoutingContext rc) {
        if (settings.applicationSecurity()) {
            // the guard worked out the user and their role, if any
            Object role = rc == null ? null : rc.get(Role.KEY);
            Map<String, Object> status = new java.util.LinkedHashMap<>();
            status.put("required", true);
            status.put("mode", "quarkus-security");
            status.put("authenticated", role instanceof Role);
            status.put("role", role instanceof Role r ? r.key() : null);
            status.put("user", HeimdallGuard.user(rc));
            return status;
        }
        if (!sessionTokens.required()) {
            return Map.of("required", false, "authenticated", true, "role", Role.ADMIN.key());
        }
        var cookie = headers.getCookies().get(SessionTokens.COOKIE);
        Optional<Role> role = cookie == null ? Optional.empty() : sessionTokens.sessionRole(cookie.getValue());
        Map<String, Object> status = new java.util.LinkedHashMap<>();
        status.put("required", true);
        status.put("mode", "token");
        status.put("authenticated", role.isPresent());
        status.put("role", role.map(Role::key).orElse(null));
        return status;
    }

    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    public Response login(LoginRequest request, @Context UriInfo uri, @Context HttpServerRequest http) {
        if (settings.applicationSecurity()) {
            return Response.status(409)
                    .entity(Map.of("message", "this application signs users in itself (heimdall.auth.mode=quarkus-security)"))
                    .build();
        }
        if (!sessionTokens.required()) {
            return Response.noContent().build();
        }
        String client = http.remoteAddress() == null ? null : http.remoteAddress().hostAddress();
        if (throttle.blocked(client)) {
            return Response.status(429).entity(Map.of("message", "too many failed logins, wait a minute")).build();
        }
        Optional<Role> role = request == null ? Optional.empty() : sessionTokens.roleForToken(request.token());
        if (role.isEmpty()) {
            throttle.failed(client);
            return Response.status(401).entity(Map.of("message", "wrong token")).build();
        }
        int maxAge = (int) Math.min(Integer.MAX_VALUE, sessionTokens.ttl().toSeconds());
        return Response.noContent().cookie(cookie(sessionTokens.newSession(role.get()), uri, maxAge)).build();
    }

    @POST
    @Path("/logout")
    public Response logout(@Context UriInfo uri, @Context HttpHeaders headers) {
        var cookie = headers.getCookies().get(SessionTokens.COOKIE);
        if (cookie != null) sessionTokens.revoke(cookie.getValue());
        return Response.noContent().cookie(cookie("", uri, 0)).build();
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
