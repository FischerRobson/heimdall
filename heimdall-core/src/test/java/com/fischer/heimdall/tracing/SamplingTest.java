package com.fischer.heimdall.tracing;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestProfile(SamplingTest.NoSampling.class)
class SamplingTest {

    public static class NoSampling implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("heimdall.tracing.sample-rate", "0", "heimdall.tracing.otel-link", "https://jaeger.example/trace/{traceId}");
        }
    }

    @Test
    void onlyFailuresAreKeptButEverythingIsCounted() throws Exception {
        given().delete("/heimdall/api/endpoints/stats").then().statusCode(204);
        for (int i = 0; i < 5; i++) given().get("/sample/hello?name=s").then().statusCode(200);
        given().get("/sample/boom").then().statusCode(500);
        Thread.sleep(300);

        given().get("/heimdall/api/traces").then()
                .body("path", not(hasItem("/sample/hello")))
                .body("path", hasItem("/sample/boom"));
        given().get("/heimdall/api/endpoints/stats").then()
                .body("endpoints.find { it.route == '/sample/hello' }.calls", is(5));
        given().get("/heimdall/api/traces/settings").then()
                .body("sampleRate", is(0.0f))
                .body("otelLink", is("https://jaeger.example/trace/{traceId}"))
                .body("openTelemetry", is(false));
    }
}
