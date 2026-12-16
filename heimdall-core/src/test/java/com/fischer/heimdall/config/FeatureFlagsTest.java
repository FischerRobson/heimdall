package com.fischer.heimdall.config;

import com.fischer.heimdall.tracing.HeimdallTrace;
import com.fischer.heimdall.tracing.TraceRegistry;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.*;

/** Sensitive features turned off one by one. */
@QuarkusTest
@TestProfile(FeatureFlagsTest.Profile.class)
class FeatureFlagsTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "heimdall.features.heap-dump", "false",
                    "heimdall.features.capture-bodies", "false",
                    "heimdall.features.capture-headers", "false",
                    "heimdall.features.logs", "false",
                    "heimdall.features.log-levels", "false",
                    "heimdall.features.config", "false",
                    "heimdall.features.scheduler-control", "false",
                    "heimdall.features.jfr", "false",
                    "heimdall.features.heap-histogram", "false");
        }
    }

    @Inject
    TraceRegistry traceRegistry;

    @Test
    void featuresEndpointReportsThem() {
        given().get("/heimdall/api/features")
                .then().statusCode(200)
                .body("'heap-dump'", is(false))
                .body("'capture-bodies'", is(false))
                .body("'capture-headers'", is(false));
    }

    @Test
    void runtimeFeaturesAreForbidden() {
        given().get("/heimdall/api/logs/recent").then().statusCode(403);
        given().get("/heimdall/api/logs/loggers").then().statusCode(403);
        given().contentType(ContentType.JSON).body(Map.of("level", "DEBUG"))
                .put("/heimdall/api/logs/loggers/x").then().statusCode(403);
        given().get("/heimdall/api/config").then().statusCode(403);
        given().post("/heimdall/api/profiling/sampling/start").then().statusCode(403);
        given().post("/heimdall/api/diagnostics/histogram").then().statusCode(403);
        given().get("/heimdall/api/diagnostics/vm").then().statusCode(200).body("inputArguments", nullValue());
        given().get("/heimdall/api/profiling/recording/download").then().statusCode(403);
        given().post("/heimdall/api/scheduler/jobs/sample-job/pause").then().statusCode(403);
        // the job list itself stays readable, without controls
        given().get("/heimdall/api/scheduler/jobs").then().statusCode(200).body("canControl", is(false));
    }

    @Test
    void heapDumpIsForbidden() {
        given().get("/heimdall/api/metrics/heapdump")
                .then().statusCode(403)
                .contentType(ContentType.JSON);
    }

    @Test
    void tracesKeepNeitherBodiesNorHeaders() {
        traceRegistry.clear();
        given().contentType(ContentType.JSON).cookie("session", "abc")
                .body(Map.of("user", "ana", "password", "x"))
                .post("/sample/login")
                .then().statusCode(200);

        HeimdallTrace trace = traceRegistry.getAll().stream()
                .filter(t -> t.getPath().endsWith("/sample/login"))
                .findFirst().orElseThrow();
        assertNull(trace.getRequestBody());
        assertNull(trace.getResponseBody());
        assertTrue(trace.getRequestHeaders() == null || trace.getRequestHeaders().isEmpty());
        assertTrue(trace.getResponseHeaders() == null || trace.getResponseHeaders().isEmpty());
        assertTrue(trace.getCookies() == null || trace.getCookies().isEmpty());
        assertEquals(200, trace.getStatus());
    }
}
