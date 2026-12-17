package com.fischer.heimdall.security;

import com.fischer.heimdall.config.HeimdallSettings;
import io.quarkus.security.identity.SecurityIdentity;
import io.quarkus.vertx.http.runtime.security.HttpAuthenticator;
import io.quarkus.vertx.http.runtime.security.QuarkusHttpUser;
import io.vertx.core.Context;
import io.vertx.core.Vertx;
import io.vertx.core.http.Cookie;
import io.vertx.ext.web.Router;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.enterprise.inject.Instance;
import lombok.RequiredArgsConstructor;

import java.net.URI;
import java.util.List;
import java.util.Optional;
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
 *   <li>With {@code heimdall.auth.mode=quarkus-security}, the application's own sign-in
 *       (OIDC, form, basic...) is used instead: the caller's roles map to Heimdall's
 *       ({@code heimdall.auth.roles.admin} and {@code .read}); a caller with neither gets
 *       403. The audit then names the user.</li>
 * </ul>
 *
 * The browser check uses Fetch Metadata ({@code Sec-Fetch-Site}), which every current
 * browser sends, and the {@code Origin} header as a second line for browsers that don't.
 * Tools such as curl send neither and are let through: they act for the person running
 * them, not for a web page.
 *
 * The guard sees every request and decides on the path as the REST layer will match
 * it: without the application's root path ({@code quarkus.http.root-path}), without
 * matrix parameters ({@code /heimdall;x/api}, which JAX-RS ignores) and with repeated
 * slashes collapsed. Matching the raw path instead let such requests skip it.
 */
@ApplicationScoped
@RequiredArgsConstructor
public class HeimdallGuard {

    // "same-site" is refused too: localhost:3000 and localhost:8080 are the same site
    private static final Set<String> ALLOWED_SITES = Set.of("same-origin", "none");

    private static final String AUTH_PATHS = "/heimdall/api/auth/";

    // reads that are actions: they pause the JVM, write big files or expose the audit trail
    private static final List<String> ADMIN_READS = List.of(
            "/heimdall/api/metrics/heapdump",
            "/heimdall/api/profiling/recording/download",
            "/heimdall/api/audit",
            "/heimdall/api/incident");
    private static final Set<String> READ_METHODS = Set.of("GET", "HEAD", "OPTIONS");

    private final HeimdallSettings settings;
    private final SessionTokens sessionTokens;
    private final LoginThrottle throttle;
    private final AuditLog audit;
    // the application's authentication (heimdall.auth.mode=quarkus-security)
    private final Instance<HttpAuthenticator> authenticator;

    /** The application user behind this request, in quarkus-security mode (null otherwise). */
    static final String USER_KEY = "heimdall.user";

    void checkMode(@Observes io.quarkus.runtime.StartupEvent event) {
        if (settings.isEnabled() && settings.applicationSecurity() && !authenticator.isResolvable()) {
            org.jboss.logging.Logger.getLogger(HeimdallGuard.class).error("heimdall.auth.mode=quarkus-security, but the "
                    + "application has no HTTP authentication (quarkus-oidc, quarkus-elytron-security-*, ...): "
                    + "the dashboard's API will answer 500.");
        }
    }

    void register(@Observes Router router) {
        // every request: runs before the dashboard's static files, the REST resources and
        // the WebSocket, and decides itself whether the path is Heimdall's
        router.route().order(Integer.MIN_VALUE).handler(this::guard);
    }

    /**
     * The path as routes match it: relative to the router's mount point (the root path),
     * matrix parameters dropped, repeated slashes collapsed.
     */
    static String canonicalPath(String path, String mountPoint) {
        String p = path == null || path.isEmpty() ? "/" : path;
        if (mountPoint != null) {
            String mount = mountPoint.endsWith("/") ? mountPoint.substring(0, mountPoint.length() - 1) : mountPoint;
            if (!mount.isEmpty() && (p.equals(mount) || p.startsWith(mount + "/"))) {
                p = p.substring(mount.length());
            }
        }
        p = p.replaceAll(";[^/]*", "").replaceAll("/{2,}", "/");
        return p.startsWith("/") ? p : "/" + p;
    }

    static boolean isHeimdall(String canonicalPath) {
        return canonicalPath.equals("/heimdall") || canonicalPath.startsWith("/heimdall/");
    }

    void guard(RoutingContext rc) {
        String path = canonicalPath(rc.normalizedPath(), rc.mountPoint());
        if (!isHeimdall(path)) {
            rc.next();
            return;
        }

        if (!settings.isEnabled()) {
            rc.response().setStatusCode(404).end();
            return;
        }

        String site = rc.request().getHeader("Sec-Fetch-Site");
        if (site != null && !ALLOWED_SITES.contains(site.toLowerCase())) {
            refuse(rc, 403, "Heimdall only answers its own dashboard, not other sites");
            return;
        }
        if (site == null && crossOrigin(rc.request().getHeader("Origin"), rc.request().getHeader("Host"))) {
            refuse(rc, 403, "Heimdall only answers its own dashboard, not other sites");
            return;
        }

        boolean action = isAction(rc.request().method().name(), path);
        if (settings.applicationSecurity()) {
            if (needsAuth(path) || path.equals(AUTH_PATHS + "status")) {
                authenticateWithApplication(rc, path, action);
            } else {
                rc.next();
            }
            return;
        }
        Caller caller = new Caller(Role.ADMIN, "anonymous");
        if (sessionTokens.required() && needsAuth(path)) {
            Auth auth = authenticate(rc);
            if (auth.outcome == Outcome.THROTTLED) {
                refuse(rc, 429, "Too many wrong tokens, wait a minute");
                return;
            }
            if (auth.outcome != Outcome.OK) {
                refuse(rc, 401, "Heimdall needs its access token (heimdall.auth.token)");
                return;
            }
            caller = auth.caller;
        }
        proceed(rc, path, action, caller);
    }

    private void proceed(RoutingContext rc, String path, boolean action, Caller caller) {
        rc.put(Role.KEY, caller.role);

        if (action || path.startsWith(AUTH_PATHS) && !"GET".equals(rc.request().method().name())) {
            audit(rc, caller, path);
        }
        if (action && caller.role != Role.ADMIN) {
            refuse(rc, 403, settings.applicationSecurity()
                    ? "This needs a Heimdall admin role (heimdall.auth.roles.admin); this user is read-only"
                    : "This needs the admin token (heimdall.auth.token); this session is read-only");
            return;
        }

        rc.next();
    }

    /**
     * quarkus-security mode: authenticates with the application's mechanisms. The guard
     * runs before Quarkus's own authentication, so it asks for the identity itself (and
     * hands it on, so it isn't worked out twice). The request is paused meanwhile: the
     * body must not flow before the body handler is there.
     */
    private void authenticateWithApplication(RoutingContext rc, String path, boolean action) {
        if (!authenticator.isResolvable()) {
            refuse(rc, 500, "heimdall.auth.mode=quarkus-security needs an authentication mechanism in the application");
            return;
        }
        boolean statusOnly = !needsAuth(path);
        Context context = Vertx.currentContext();
        rc.request().pause();
        authenticator.get().attemptAuthentication(rc).subscribe().with(
                identity -> continueOn(context, () -> {
                    rc.request().resume();
                    if (identity != null) QuarkusHttpUser.setIdentity(identity, rc);
                    if (identity == null || identity.isAnonymous()) {
                        if (statusOnly) rc.next();
                        else refuse(rc, 401, "Sign in to the application first");
                        return;
                    }
                    String user = identity.getPrincipal().getName();
                    rc.put(USER_KEY, user);
                    Role role = roleOf(identity);
                    if (role == null) {
                        if (statusOnly) rc.next();
                        else refuse(rc, 403, "This user has no Heimdall role (heimdall.auth.roles.admin or .read)");
                        return;
                    }
                    proceed(rc, path, action, new Caller(role, user));
                }),
                failure -> continueOn(context, () -> {
                    rc.request().resume();
                    if (statusOnly) rc.next();
                    else refuse(rc, 401, "Sign in to the application first");
                }));
    }

    private static void continueOn(Context context, Runnable step) {
        if (context == null || Vertx.currentContext() == context) step.run();
        else context.runOnContext(ignored -> step.run());
    }

    Role roleOf(SecurityIdentity identity) {
        for (String r : settings.adminRoles()) if (identity.hasRole(r)) return Role.ADMIN;
        for (String r : settings.readRoles()) if (identity.hasRole(r)) return Role.READ;
        return null;
    }

    /** The application user of a request, in quarkus-security mode. */
    public static String user(RoutingContext rc) {
        return rc == null ? null : rc.get(USER_KEY);
    }

    /** Anything that changes the application or pauses the JVM: every write, and a few reads. */
    static boolean isAction(String method, String path) {
        if (!path.startsWith("/heimdall/api/") || path.startsWith(AUTH_PATHS)) return false;
        if (!READ_METHODS.contains(method)) return true;
        for (String prefix : ADMIN_READS) {
            if (path.equals(prefix) || path.startsWith(prefix + "/")) return true;
        }
        return false;
    }

    private void audit(RoutingContext rc, Caller caller, String path) {
        String method = rc.request().method().name();
        String address = clientAddress(rc);
        rc.addEndHandler(ignored -> audit.record(new AuditEntry(System.currentTimeMillis(), caller.actor,
                address, caller.role.key(), method, path, rc.response().getStatusCode())));
    }

    private static boolean needsAuth(String path) {
        boolean data = path.startsWith("/heimdall/api/") || path.startsWith("/heimdall/ws/");
        return data && !path.startsWith(AUTH_PATHS);
    }

    private enum Outcome { OK, MISSING, THROTTLED }

    private record Caller(Role role, String actor) {}

    private record Auth(Outcome outcome, Caller caller) {
        static final Auth MISSING = new Auth(Outcome.MISSING, null);
        static final Auth THROTTLED = new Auth(Outcome.THROTTLED, null);
    }

    private Auth authenticate(RoutingContext rc) {
        Cookie cookie = rc.request().getCookie(SessionTokens.COOKIE);
        if (cookie != null) {
            Optional<Role> role = sessionTokens.sessionRole(cookie.getValue());
            if (role.isPresent()) {
                return new Auth(Outcome.OK, new Caller(role.get(), SessionTokens.sessionLabel(cookie.getValue())));
            }
        }
        String authorization = rc.request().getHeader("Authorization");
        if (authorization != null && authorization.regionMatches(true, 0, "Bearer ", 0, 7)) {
            // a wrong bearer token counts like a wrong login: no guessing through the header
            String client = clientAddress(rc);
            if (throttle.blocked(client)) return Auth.THROTTLED;
            Optional<Role> role = sessionTokens.roleForToken(authorization.substring(7).trim());
            if (role.isPresent()) return new Auth(Outcome.OK, new Caller(role.get(), "bearer token"));
            throttle.failed(client);
        }
        return Auth.MISSING;
    }

    private static String clientAddress(RoutingContext rc) {
        var address = rc.request().remoteAddress();
        return address == null ? null : address.hostAddress();
    }

    /** An Origin header naming another host than the one asked (null Origin: not a browser call). */
    static boolean crossOrigin(String origin, String host) {
        if (origin == null || host == null) return false;
        if ("null".equals(origin)) return true;   // sandboxed iframes, file:// pages
        try {
            URI uri = URI.create(origin);
            String originHost = uri.getHost() + (uri.getPort() >= 0 ? ":" + uri.getPort() : "");
            String defaultPort = "https".equalsIgnoreCase(uri.getScheme()) ? ":443" : ":80";
            String h = host.toLowerCase();
            String o = originHost.toLowerCase();
            return !(o.equals(h) || (o + defaultPort).equals(h) || o.equals(h + defaultPort));
        } catch (IllegalArgumentException e) {
            return true;
        }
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
