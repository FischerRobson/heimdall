package com.fischer.heimdall.tracing;

import com.fischer.heimdall.endpoints.EndpointStatsRegistry;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

/** heimdall.tracing.exclude-paths: no trace for those paths, endpoint stats still counted. */
@QuarkusTest
@TestProfile(ExcludePathsTest.Profile.class)
class ExcludePathsTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("heimdall.tracing.exclude-paths", "/sample/hello,/sample/items/**");
        }
    }

    @Inject
    TraceRegistry traceRegistry;

    @Inject
    EndpointStatsRegistry endpointStats;

    @Test
    void excludedPathsAreCountedButNotTraced() {
        traceRegistry.clear();
        endpointStats.reset();

        given().get("/sample/hello?name=x").then().statusCode(200);
        given().get("/sample/items/3").then().statusCode(200);
        given().get("/sample/boom").then().statusCode(500);

        assertTrue(traceRegistry.getAll().stream().noneMatch(t -> t.getPath().contains("/sample/hello")));
        assertTrue(traceRegistry.getAll().stream().noneMatch(t -> t.getPath().contains("/sample/items")));
        assertTrue(traceRegistry.getAll().stream().anyMatch(t -> t.getPath().endsWith("/sample/boom")));

        assertTrue(endpointStats.snapshot().stream().anyMatch(e -> e.route().equals("/sample/hello") && e.calls() == 1));
        assertTrue(endpointStats.snapshot().stream().anyMatch(e -> e.route().equals("/sample/items/{id}") && e.calls() == 1));
    }
}
