package com.fischer.heimdall.kubernetes;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Optional;

@ApplicationScoped
public class KubernetesSettings {
    @ConfigProperty(name = "heimdall.kubernetes.selector")
    Optional<String> selector;

    @ConfigProperty(name = "heimdall.kubernetes.namespace")
    Optional<String> namespace;

    @ConfigProperty(name = "heimdall.kubernetes.port", defaultValue = "8080")
    int port;

    @ConfigProperty(name = "heimdall.kubernetes.scheme", defaultValue = "http")
    String scheme;

    @ConfigProperty(name = "heimdall.hub.token")
    Optional<String> token;

    public Optional<String> selector() {
        return selector.filter(v -> !v.isBlank());
    }

    public Optional<String> namespace() {
        return namespace;
    }

    public int port() {
        return port;
    }

    public String scheme() {
        return scheme;
    }

    public Optional<String> token() {
        return token;
    }

    public String self() {
        return System.getenv("HOSTNAME");
    }
}
