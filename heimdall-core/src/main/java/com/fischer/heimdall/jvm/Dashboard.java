package com.fischer.heimdall.jvm;

import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.health.HeimdallVersion;
import io.quarkus.runtime.LaunchMode;
import io.quarkus.runtime.ShutdownEvent;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;

import javax.management.ObjectName;
import java.lang.management.ManagementFactory;

/** Registers {@code com.fischer.heimdall:type=Dashboard} while Heimdall is on. */
@ApplicationScoped
public class Dashboard implements DashboardMBean {

    public static final String NAME = "com.fischer.heimdall:type=Dashboard";
    private static final Logger LOG = Logger.getLogger(Dashboard.class);

    @Inject
    HeimdallSettings settings;

    private volatile String url;

    void onStart(@Observes StartupEvent event) {
        if (!settings.isEnabled()) return;
        var config = ConfigProvider.getConfig();
        String portKey = LaunchMode.current() == LaunchMode.TEST ? "quarkus.http.test-port" : "quarkus.http.port";
        int port = config.getOptionalValue(portKey, Integer.class).orElse(8080);
        String root = config.getOptionalValue("quarkus.http.root-path", String.class).orElse("/");
        url = "http://localhost:" + port + (root.endsWith("/") ? root : root + "/") + "heimdall/";
        try {
            ObjectName name = new ObjectName(NAME);
            var server = ManagementFactory.getPlatformMBeanServer();
            if (!server.isRegistered(name)) server.registerMBean(new javax.management.StandardMBean(new Dashboard.View(this), DashboardMBean.class), name);
        } catch (Exception e) {
            LOG.debugv("could not register {0}: {1}", NAME, e.toString());
        }
    }

    void onStop(@Observes ShutdownEvent event) {
        try {
            var server = ManagementFactory.getPlatformMBeanServer();
            ObjectName name = new ObjectName(NAME);
            if (server.isRegistered(name)) server.unregisterMBean(name);
        } catch (Exception ignored) {
            // shutting down anyway
        }
    }

    @Override
    public String getUrl() {
        return url;
    }

    @Override
    public String getVersion() {
        return HeimdallVersion.get();
    }

    @Override
    public boolean isProtected() {
        return settings.applicationSecurity() || settings.authToken().isPresent() || settings.readToken().isPresent();
    }

    /** The registered object: a plain class (the CDI bean itself is a proxy). */
    public static final class View implements DashboardMBean {
        private final String url;
        private final String version;
        private final boolean secured;

        View(Dashboard dashboard) {
            this.url = dashboard.getUrl();
            this.version = dashboard.getVersion();
            this.secured = dashboard.isProtected();
        }

        @Override
        public String getUrl() {
            return url;
        }

        @Override
        public String getVersion() {
            return version;
        }

        @Override
        public boolean isProtected() {
            return secured;
        }
    }
}
