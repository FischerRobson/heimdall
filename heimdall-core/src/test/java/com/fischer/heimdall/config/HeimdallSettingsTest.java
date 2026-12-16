package com.fischer.heimdall.config;

import io.quarkus.runtime.LaunchMode;
import io.smallrye.config.PropertiesConfigSource;
import io.smallrye.config.SmallRyeConfigBuilder;
import org.eclipse.microprofile.config.Config;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HeimdallSettingsTest {

    private static Config config(Map<String, String> values) {
        return new SmallRyeConfigBuilder()
                .withSources(new PropertiesConfigSource(values, "test", 500))
                .build();
    }

    @Test
    void onInDevAndTestWithEverythingByDefault() {
        for (LaunchMode mode : new LaunchMode[]{LaunchMode.DEVELOPMENT, LaunchMode.TEST}) {
            HeimdallSettings settings = new HeimdallSettings(config(Map.of()), mode);
            assertTrue(settings.isEnabled());
            for (Feature feature : Feature.values()) {
                assertTrue(settings.isOn(feature), feature + " in " + mode);
            }
        }
    }

    @Test
    void offInProdUnlessEnabled() {
        HeimdallSettings settings = new HeimdallSettings(config(Map.of()), LaunchMode.NORMAL);
        assertFalse(settings.isEnabled());
        assertFalse(settings.isOn(Feature.HEAP_DUMP));
    }

    @Test
    void enabledInProdKeepsSensitiveFeaturesOff() {
        HeimdallSettings settings = new HeimdallSettings(
                config(Map.of("heimdall.enabled", "true")), LaunchMode.NORMAL);
        assertTrue(settings.isEnabled());
        assertFalse(settings.isOn(Feature.HEAP_DUMP));
        assertFalse(settings.isOn(Feature.CAPTURE_BODIES));
        assertFalse(settings.isOn(Feature.CAPTURE_HEADERS));
    }

    @Test
    void featuresCanBeTurnedOnInProdAndOffInDev() {
        HeimdallSettings prod = new HeimdallSettings(config(Map.of(
                "heimdall.enabled", "true",
                "heimdall.features.heap-dump", "true")), LaunchMode.NORMAL);
        assertTrue(prod.isOn(Feature.HEAP_DUMP));
        assertFalse(prod.isOn(Feature.CAPTURE_BODIES));

        HeimdallSettings dev = new HeimdallSettings(
                config(Map.of("heimdall.features.capture-bodies", "false")), LaunchMode.DEVELOPMENT);
        assertFalse(dev.isOn(Feature.CAPTURE_BODIES));
        assertTrue(dev.isOn(Feature.HEAP_DUMP));
    }

    @Test
    void disabledTurnsEveryFeatureOff() {
        HeimdallSettings settings = new HeimdallSettings(config(Map.of(
                "heimdall.enabled", "false",
                "heimdall.features.heap-dump", "true")), LaunchMode.DEVELOPMENT);
        assertFalse(settings.isOn(Feature.HEAP_DUMP));
    }

    @Test
    void blankTokenMeansNoToken() {
        HeimdallSettings settings = new HeimdallSettings(
                config(Map.of("heimdall.auth.token", "   ")), LaunchMode.DEVELOPMENT);
        assertTrue(settings.authToken().isEmpty());
    }

    @Test
    void featuresAreListedByKey() {
        HeimdallSettings settings = new HeimdallSettings(config(Map.of(
                "heimdall.enabled", "true")), LaunchMode.NORMAL);
        assertEquals(Map.of("heap-dump", false, "capture-bodies", false, "capture-headers", false,
                        "logs", false, "log-levels", false, "config", false,
                        "scheduler-control", false, "cache-control", false, "jfr", false,
                        "heap-histogram", false),
                settings.features());
    }
}
