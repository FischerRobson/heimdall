package com.fischer.heimdall.security;

import com.fischer.heimdall.beans.MethodStatsRegistry;
import com.fischer.heimdall.tracing.TraceRegistry;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** heimdall.enabled=false: as if the dependency weren't there. */
@QuarkusTest
@TestProfile(HeimdallDisabledTest.Profile.class)
class HeimdallDisabledTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("heimdall.enabled", "false");
        }
    }

    @Inject
    TraceRegistry traceRegistry;

    @Inject
    MethodStatsRegistry statsRegistry;

    @ParameterizedTest
    @ValueSource(strings = {"/heimdall/api/metrics", "/heimdall/api/health", "/heimdall/api/metrics/heapdump",
            "/heimdall/", "/heimdall", "/heimdall/ws/metrics", "/heimdall;x/api/metrics", "/heimdall/api;x/metrics"})
    void everyHeimdallRouteIsGone(String path) {
        given().urlEncodingEnabled(false).redirects().follow(false).get(path).then().statusCode(404);
    }

    @Test
    void hostRequestsAreNeitherTracedNorCounted() {
        traceRegistry.clear();
        statsRegistry.reset();

        given().get("/sample/hello?name=x").then().statusCode(200);

        assertTrue(traceRegistry.getAll().isEmpty());
        assertTrue(statsRegistry.snapshot().isEmpty());
    }
}
