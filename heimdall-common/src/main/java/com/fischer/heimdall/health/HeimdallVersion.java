package com.fischer.heimdall.health;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

/** The heimdall-core artifact version, written into the jar at build time. */
public final class HeimdallVersion {

    private static final String RESOURCE = "/META-INF/heimdall/version.properties";
    private static final String UNKNOWN = "unknown";
    private static final String VERSION = load();

    private HeimdallVersion() {}

    public static String get() {
        return VERSION;
    }

    private static String load() {
        try (InputStream in = HeimdallVersion.class.getResourceAsStream(RESOURCE)) {
            if (in == null) return UNKNOWN;
            Properties props = new Properties();
            props.load(in);
            String version = props.getProperty("version", "").trim();
            // unfiltered (e.g. run straight from an IDE without Maven) — don't show the placeholder
            return version.isEmpty() || version.startsWith("${") ? UNKNOWN : version;
        } catch (IOException e) {
            return UNKNOWN;
        }
    }
}
