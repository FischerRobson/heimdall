package com.fischer.heimdall.security;

import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.exceptions.ExceptionMappers;
import io.vertx.core.http.HttpServerRequest;
import io.vertx.ext.web.RoutingContext;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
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
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Path("/heimdall/api/auth")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AuthResource {
    private final SessionTokens sessionTokens;
    private final LoginThrottle throttle;
    private final HeimdallSettings settings;

    public record LoginRequest(String token) {}

    @GET
    @Path("/status")
    public Response status(@Context HttpHeaders headers, @Context RoutingContext rc) {
        if (settings.applicationSecurity()) {
            Object role = rc == null ? null : rc.get(Role.KEY);
            Map<String, Object> status = new LinkedHashMap<>();
            status.put("required", true);
            status.put("mode", "quarkus-security");
            status.put("authenticated", role instanceof Role);
            status.put("role", role instanceof Role r ? r.key() : null);
            status.put("user", HeimdallGuard.user(rc));
            return Response.ok(status).build();
        }
        if (!sessionTokens.required()) {
            return Response.ok(Map.of("required", false, "authenticated", true, "role", Role.ADMIN.key())).build();
        }
        var cookie = headers.getCookies().get(SessionTokens.COOKIE);
        Optional<Role> role = cookie == null ? Optional.empty() : sessionTokens.sessionRole(cookie.getValue());
        Map<String, Object> status = new LinkedHashMap<>();
        status.put("required", true);
        status.put("mode", "token");
        status.put("authenticated", role.isPresent());
        status.put("role", role.map(Role::key).orElse(null));
        return Response.ok(status).build();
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

    @ServerExceptionMapper
    public Response mapIllegalArgument(IllegalArgumentException e) {
        return ExceptionMappers.badRequest(e);
    }

    @ServerExceptionMapper
    public Response mapNotFound(NotFoundException e) {
        return ExceptionMappers.notFound();
    }

    @ServerExceptionMapper
    public Response mapNullPointer(NullPointerException e) {
        return ExceptionMappers.nullPointer(e);
    }

    @ServerExceptionMapper
    public Response mapException(Exception e) {
        return ExceptionMappers.internalError(e);
    }
}
