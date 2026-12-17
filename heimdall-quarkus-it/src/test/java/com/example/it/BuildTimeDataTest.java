package com.example.it;

import com.fischer.heimdall.beans.BeansService;
import com.fischer.heimdall.endpoints.RouteTemplates;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/** In the JVM only: the build's data reached heimdall-core, so it skips reflection. */
@QuarkusTest
class BuildTimeDataTest {

    @Test
    void routesAndBeansWerePreset() {
        assertTrue(RouteTemplates.presetSize() >= 2, "templates: " + RouteTemplates.presetSize());
        assertTrue(BeansService.hasPreset());
    }
}
