package com.fischer.heimdall.security;

import com.fischer.heimdall.config.HeimdallSettings;
import io.vertx.core.http.Cookie;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import lombok.RequiredArgsConstructor;

import java.util.Set;

/**
 * Sits in front of everything under /heimdall — dashboard, REST API and WebSocket.
 *
 * <ul>
 *   <li>Heimdall off ({@code heimdall.enabled}, off in prod unless set): every route
 *       answers 404, and nothing is traced, counted or collected.</li>
 *   <li>Requests a browser sends on behalf of another site are refused. Without this,
 *       any page open in the developer's browser could trigger a heap dump (pausing the
 *       JVM and filling the disk) with a plain {@code <img src>}, or read live metrics
 *       over the WebSocket, which CORS does not cover.</li>
 *   <li>With {@code heimdall.auth.token} set, the API and the WebSocket need the token:
 *       as {@code Authorization: Bearer <token>} (scripts, curl) or as the session
 *       cookie the dashboard's login sets (the browser can't add headers to a
 *       WebSocket). The dashboard's static files stay public so it can show the login;
 *       they hold no data.</li>
 * </ul>
 *
 * The browser check uses Fetch Metadata ({@code Sec-Fetch-Site}), which every current
 * browser sends. Tools such as curl don't send it and are let through: they act for the
 * person running them, not for a web page.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class HeimdallGuard {

    // "same-site" is refused too: localhost:3000 and localhost:8080 are the same site
    private static final Set<String> ALLOWED_SITES = Set.of("same-origin", "none");

    private static final String AUTH_PATHS = "/heimdall/api/auth/";

    private final HeimdallSettings settings;
    private final SessionTokens sessionTokens;

    void register(@Observes Router router) {
        // runs before the dashboard's static files, the REST resources and the WebSocket
        router.routeWithRegex("^/heimdall(/.*)?$").order(Integer.MIN_VALUE).handler(this::guard);
    }

    void guard(RoutingContext rc) {
        if (!settings.isEnabled()) {
            rc.response().setStatusCode(404).end();
            return;
        }

        String site = rc.request().getHeader("Sec-Fetch-Site");
        if (site != null && !ALLOWED_SITES.contains(site.toLowerCase())) {
            refuse(rc, 403, "Heimdall only answers its own dashboard, not other sites");
            return;
        }

        if (sessionTokens.required() && needsAuth(rc.normalizedPath()) && !authenticated(rc)) {
            refuse(rc, 401, "Heimdall needs its access token (heimdall.auth.token)");
            return;
        }

        rc.next();
    }

    private static boolean needsAuth(String path) {
        boolean data = path.startsWith("/heimdall/api/") || path.startsWith("/heimdall/ws/");
        return data && !path.startsWith(AUTH_PATHS);
    }

    private boolean authenticated(RoutingContext rc) {
        String authorization = rc.request().getHeader("Authorization");
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)
                && sessionTokens.matchesToken(authorization.substring(7).trim())) {
            return true;
        }
        Cookie cookie = rc.request().getCookie(SessionTokens.COOKIE);
        return cookie != null && sessionTokens.matchesSession(cookie.getValue());
    }

    private static void refuse(RoutingContext rc, int status, String message) {
        rc.response()
                .setStatusCode(status)
                .putHeader("Content-Type", "application/json")
                .end("{\"status\":" + status + ",\"message\":\"" + message + "\"}");
    }

    public boolean isEnabled() {
        return settings.isEnabled();
    }
}
