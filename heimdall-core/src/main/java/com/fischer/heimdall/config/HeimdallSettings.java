package com.fischer.heimdall.config;

import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;

import java.util.EnumMap;
import java.util.LinkedHashMap;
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
        for (Feature feature : Feature.values()) {
            boolean byDefault = !(prod && feature.sensitive());
            features.put(feature, config
                    .getOptionalValue("heimdall.features." + feature.key(), Boolean.class)
                    .orElse(byDefault));
        }
    }

    void onStart(@Observes StartupEvent event) {
        if (enabled && prod && authToken.isEmpty()) {
            LOG.warn("Heimdall is enabled in prod without heimdall.auth.token: anyone who can reach "
                    + "/heimdall can read the dashboard. Set a token, or heimdall.enabled=false.");
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Optional<String> authToken() {
        return authToken;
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
