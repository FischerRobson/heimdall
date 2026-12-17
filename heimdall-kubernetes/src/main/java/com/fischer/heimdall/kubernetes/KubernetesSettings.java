package com.fischer.heimdall.kubernetes;

import jakarta.enterprise.context.ApplicationScoped;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.util.Optional;

/**
 * <ul>
 *   <li>heimdall.kubernetes.selector: label selector of the pods to watch
 *       (app.kubernetes.io/part-of=shop); without it, only this application's own pod</li>
 *   <li>heimdall.kubernetes.namespace: where to look (default: the client's, i.e. this pod's)</li>
 *   <li>heimdall.kubernetes.port / .scheme: where each pod serves /heimdall (8080, http)</li>
 * </ul>
 */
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

    // accessors: other beans see this one through its client proxy, never its fields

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

    /** This pod's name: Kubernetes sets HOSTNAME to it. */
    public String self() {
        return System.getenv("HOSTNAME");
    }
}
