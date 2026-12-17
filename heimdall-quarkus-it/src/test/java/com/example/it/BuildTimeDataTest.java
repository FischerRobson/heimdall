package com.example.it;

import com.fischer.heimdall.beans.BeansService;
import com.fischer.heimdall.endpoints.RouteTemplates;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class BuildTimeDataTest {
    @Test
    void routesAndBeansWerePreset() {
        assertTrue(RouteTemplates.presetSize() >= 2, "templates: " + RouteTemplates.presetSize());
        assertTrue(BeansService.hasPreset());
    }
}
