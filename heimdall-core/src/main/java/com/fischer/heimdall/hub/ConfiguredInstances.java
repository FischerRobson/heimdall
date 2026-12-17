package com.fischer.heimdall.hub;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * heimdall.hub.instances=orders=http://orders:8080,billing=http://billing:8080, with
 * heimdall.hub.token sent to all of them (a read token is enough: the hub only reads).
 */
@ApplicationScoped
public class ConfiguredInstances implements InstanceProvider {

    @ConfigProperty(name = "heimdall.hub.instances")
    Optional<List<String>> entries;

    @ConfigProperty(name = "heimdall.hub.token")
    Optional<String> token;

    @Override
    public List<HubInstance> instances() {
        List<HubInstance> instances = new ArrayList<>();
        for (String raw : entries.orElse(List.of())) {
            String entry = raw.trim();
            int eq = entry.indexOf('=');
            if (eq <= 0 || eq == entry.length() - 1) continue;
            String url = entry.substring(eq + 1).trim().replaceAll("/+$", "");
            if (!url.startsWith("http://") && !url.startsWith("https://")) continue;
            instances.add(new HubInstance(entry.substring(0, eq).trim(), url, token.orElse(null), "config", Map.of()));
        }
        return instances;
    }
}
