package com.fischer.heimdall.security;

import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Set;

/**
 * Sits in front of everything under /heimdall — dashboard, REST API and WebSocket.
 *
 * <ul>
 *   <li>{@code heimdall.enabled=false} turns Heimdall off: every route answers 404, and
 *       nothing is traced, counted or collected. A kill switch for a build that carries
 *       the dependency into an environment where it must not run.</li>
 *   <li>Requests a browser sends on behalf of another site are refused. Without this,
 *       any page open in the developer's browser could trigger a heap dump (pausing the
 *       JVM and filling the disk) with a plain {@code <img src>}, or read live metrics
 *       over the WebSocket, which CORS does not cover.</li>
 * </ul>
 *
 * The browser check uses Fetch Metadata ({@code Sec-Fetch-Site}), which every current
 * browser sends. Tools such as curl don't send it and are let through: they act for the
 * person running them, not for a web page.
 */
@ApplicationScoped
public class HeimdallGuard {

    // "same-site" is refused too: localhost:3000 and localhost:8080 are the same site
    private static final Set<String> ALLOWED_SITES = Set.of("same-origin", "none");

    @ConfigProperty(name = "heimdall.enabled", defaultValue = "true")
    boolean enabled;

    void register(@Observes Router router) {
        // runs before the dashboard's static files, the REST resources and the WebSocket
        router.routeWithRegex("^/heimdall(/.*)?$").order(Integer.MIN_VALUE).handler(this::guard);
    }

    void guard(RoutingContext rc) {
        if (!enabled) {
            rc.response().setStatusCode(404).end();
            return;
        }

        String site = rc.request().getHeader("Sec-Fetch-Site");
        if (site != null && !ALLOWED_SITES.contains(site.toLowerCase())) {
            rc.response()
                    .setStatusCode(403)
                    .putHeader("Content-Type", "application/json")
                    .end("{\"status\":403,\"message\":\"Heimdall only answers its own dashboard, not other sites\"}");
            return;
        }

        rc.next();
    }

    public boolean isEnabled() {
        return enabled;
    }
}
