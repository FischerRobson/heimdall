package com.fischer.heimdall.runtime;

import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.tracing.Redactor;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.eclipse.microprofile.config.ConfigValue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * The effective configuration — every property with its value, the source that won and
 * that source's ordinal — and the Quarkus extensions on the classpath.
 *
 * Values are masked when the property name looks secret (password, token, key...), and
 * credentials inside URLs ({@code //user:pass@host}, {@code password=...}) are masked
 * in any value.
 */
@Path("/heimdall/api/config")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class ConfigResource {

    private static final Pattern URL_USERINFO = Pattern.compile("(//[^/:@\\s]+:)[^@\\s]+(@)");
    private static final Pattern PASSWORD_PARAM = Pattern.compile(
            "(?i)((?:password|passwd|pwd|secret|token|apikey|api_key|key)\\s*=\\s*)(\"[^\"]*\"|'[^']*'|[^&;,\\s]+)");
    // names the trace redaction lets through but that are secrets in configuration:
    // "app.encryption-key", "SIGNING_KEY", "...keystore-pass", "SENTRY_DSN"
    private static final Pattern SECRET_CONFIG_NAME = Pattern.compile(
            "(?i).*(?:key|pass|dsn|salt)|.*(?:pwd|passphrase|private).*");
    private static final int MAX_VALUE = 2000;

    private final HeimdallSettings settings;

    public record Property(String name, String value, String source, int ordinal, boolean masked) {}

    public record Extension(String artifact, String name) {}

    @GET
    public Response config() {
        if (!settings.isOn(Feature.CONFIG)) return LoggersResource.off(Feature.CONFIG);
        Config config = ConfigProvider.getConfig();
        List<Property> properties = new ArrayList<>();
        for (String name : new TreeSet<>(names(config))) {
            ConfigValue value = config.getConfigValue(name);
            if (value == null || value.getRawValue() == null) continue;
            boolean secret = isSecretName(name);
            String shown = secret ? Redactor.MASK : maskInline(value.getRawValue());
            properties.add(new Property(name, shown, value.getSourceName(), value.getSourceOrdinal(),
                    secret || !shown.equals(value.getRawValue())));
        }
        return Response.ok(Map.of("properties", properties, "extensions", extensions())).build();
    }

    public static boolean isSecretName(String name) {
        return Redactor.isSensitiveName(name) || SECRET_CONFIG_NAME.matcher(name).matches();
    }

    public static String maskInline(String value) {
        String masked = URL_USERINFO.matcher(value).replaceAll("$1" + Redactor.MASK + "$2");
        masked = PASSWORD_PARAM.matcher(masked).replaceAll("$1" + Redactor.MASK);
        return masked.length() > MAX_VALUE ? masked.substring(0, MAX_VALUE) + "... (truncated)" : masked;
    }

    private static List<String> names(Config config) {
        List<String> names = new ArrayList<>();
        config.getPropertyNames().forEach(names::add);
        return names;
    }

    /** From each extension's runtime jar: META-INF/quarkus-extension.properties (+ .yaml for the name). */
    static List<Extension> extensions() {
        List<Extension> extensions = new ArrayList<>();
        ClassLoader loader = Thread.currentThread().getContextClassLoader();
        try {
            for (URL url : Collections.list(loader.getResources("META-INF/quarkus-extension.properties"))) {
                Properties props = new Properties();
                try (InputStream in = url.openStream()) {
                    props.load(in);
                }
                String artifact = props.getProperty("artifact");
                if (artifact == null) {
                    // older descriptors don't carry it: derive it from the deployment artifact
                    String deployment = props.getProperty("deployment-artifact", "");
                    artifact = deployment.replace("-deployment", "");
                }
                extensions.add(new Extension(artifact.replace("::jar", ""), yamlName(url)));
            }
        } catch (IOException ignored) {
            // whatever was found so far
        }
        extensions.sort(Comparator.comparing(Extension::artifact));
        return extensions;
    }

    private static String yamlName(URL propertiesUrl) {
        String yaml = propertiesUrl.toString().replace("quarkus-extension.properties", "quarkus-extension.yaml");
        try (InputStream in = java.net.URI.create(yaml).toURL().openStream()) {
            for (String line : new String(in.readAllBytes()).split("\n")) {
                if (line.startsWith("name:")) return line.substring(5).trim().replaceAll("^\"|\"$", "");
            }
        } catch (IOException | RuntimeException ignored) {
            // no yaml: no name
        }
        return null;
    }
}
