package com.fischer.heimdall.config;

import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;

import java.time.Duration;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * What is switched on, resolved once at startup.
 *
 * <ul>
 *   <li>{@code heimdall.enabled} — when not set, Heimdall runs in dev and test and stays
 *       off in prod: a dependency that ships to production by accident exposes nothing.
 *       Set it to {@code true} to run it in prod on purpose.</li>
 *   <li>{@code heimdall.auth.token} — when set, the API and the WebSocket require it
 *       (see {@code HeimdallGuard}).</li>
 *   <li>{@code heimdall.features.<key>} — see {@link Feature}.</li>
 * </ul>
 */
@ApplicationScoped
public class HeimdallSettings {

    private static final Logger LOG = Logger.getLogger(HeimdallSettings.class);

    private final boolean prod;
    private final boolean enabled;
    private final Optional<String> authToken;
    private final Optional<String> readToken;
    private final boolean applicationSecurity;
    private final List<String> adminRoles;
    private final List<String> readRoles;
    private final Duration sessionTtl;
    private final Map<Feature, Boolean> features = new EnumMap<>(Feature.class);

    public HeimdallSettings() {
        this(ConfigProvider.getConfig(), LaunchMode.current());
    }

    // for tests: any config and launch mode
    public HeimdallSettings(Config config, LaunchMode mode) {
        this.prod = mode == LaunchMode.NORMAL;
        this.enabled = config.getOptionalValue("heimdall.enabled", Boolean.class).orElse(!prod);
        this.authToken = config.getOptionalValue("heimdall.auth.token", String.class)
                .map(String::trim)
                .filter(t -> !t.isEmpty());
        this.readToken = config.getOptionalValue("heimdall.auth.read-token", String.class)
                .map(String::trim)
                .filter(t -> !t.isEmpty());
        String authMode = config.getOptionalValue("heimdall.auth.mode", String.class).orElse("token").trim();
        if (!authMode.equals("token") && !authMode.equals("quarkus-security")) {
            throw new IllegalArgumentException("heimdall.auth.mode must be token or quarkus-security, not " + authMode);
        }
        this.applicationSecurity = authMode.equals("quarkus-security");
        this.adminRoles = roles(config, "heimdall.auth.roles.admin", "heimdall-admin");
        this.readRoles = roles(config, "heimdall.auth.roles.read", "heimdall-read");
        this.sessionTtl = config.getOptionalValue("heimdall.auth.session-ttl", String.class)
                .map(io.quarkus.runtime.configuration.DurationConverter::parseDuration)
                .filter(d -> !d.isNegative() && !d.isZero())
                .orElse(Duration.ofHours(12));
        for (Feature feature : Feature.values()) {
            boolean byDefault = !(prod && feature.sensitive());
            features.put(feature, config
                    .getOptionalValue("heimdall.features." + feature.key(), Boolean.class)
                    .orElse(byDefault));
        }
    }

    private static List<String> roles(Config config, String key, String byDefault) {
        return config.getOptionalValue(key, String.class)
                .map(v -> java.util.Arrays.stream(v.split(",")).map(String::trim).filter(r -> !r.isEmpty()).toList())
                .orElse(List.of(byDefault));
    }

    void onStart(@Observes StartupEvent event) {
        if (enabled && applicationSecurity && (authToken.isPresent() || readToken.isPresent())) {
            LOG.warn("heimdall.auth.mode=quarkus-security: heimdall.auth.token and read-token are ignored, "
                    + "access goes by the application's roles (heimdall.auth.roles.admin / .read).");
        }
        if (enabled && prod && authToken.isEmpty() && !applicationSecurity) {
            LOG.warn("Heimdall is enabled in prod without heimdall.auth.token: anyone who can reach "
                    + "/heimdall can read the dashboard. Set a token, or heimdall.enabled=false.");
        }
        if (enabled && readToken.isPresent() && authToken.isEmpty()) {
            LOG.warn("heimdall.auth.read-token is set without heimdall.auth.token: the dashboard is "
                    + "read-only for everyone, no action (heap dump, log levels, jobs...) can run.");
        }
        if (enabled && readToken.isPresent() && readToken.equals(authToken)) {
            LOG.warn("heimdall.auth.read-token is the same as heimdall.auth.token: it grants admin access.");
        }
        if (enabled && (authToken.map(t -> t.length() < 16).orElse(false)
                || readToken.map(t -> t.length() < 16).orElse(false))) {
            LOG.warn("a heimdall.auth token is shorter than 16 characters: use a long random value "
                    + "(e.g. openssl rand -hex 32).");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    /**
     * heimdall.auth.mode=quarkus-security: the application's own sign-in (OIDC, form, basic...)
     * decides who is who, and its roles map to Heimdall's (heimdall.auth.roles.*).
     */
    public boolean applicationSecurity() {
        return applicationSecurity;
    }

    /** Application roles that make a caller Heimdall admin (heimdall.auth.roles.admin, heimdall-admin by default). */
    public List<String> adminRoles() {
        return adminRoles;
    }

    /** Application roles for read-only access (heimdall.auth.roles.read, heimdall-read by default). */
    public List<String> readRoles() {
        return readRoles;
    }

    public Optional<String> authToken() {
        if (applicationSecurity) return Optional.empty();
        return authToken;
    }

    /** Grants read-only access: the dashboard, but no actions. */
    public Optional<String> readToken() {
        if (applicationSecurity) return Optional.empty();
        return readToken;
    }

    /** How long a dashboard login lasts ({@code heimdall.auth.session-ttl}, 12h by default). */
    public Duration sessionTtl() {
        return sessionTtl;
    }

    public boolean isOn(Feature feature) {
        return enabled && features.get(feature);
    }

    /** Every feature by its configuration key, in declaration order. */
    public Map<String, Boolean> features() {
        Map<String, Boolean> view = new LinkedHashMap<>();
        for (Feature feature : Feature.values()) {
            boolean on = isOn(feature);
            // switched on but impossible here (e.g. a native image without JFR)
            if (feature == Feature.JFR) on = on && com.fischer.heimdall.profiling.JfrSupport.available();
            view.put(feature.key(), on);
        }
        return view;
    }
}
