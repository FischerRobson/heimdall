package com.fischer.heimdall.hub;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestProfile(HubTest.Hub.class)
class HubTest {

    public static class Hub implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    // the test app watches itself, plus one that isn't there and one that isn't valid
                    "heimdall.hub.instances", "self=http://localhost:${quarkus.http.test-port:8081}/,"
                            + "gone=http://localhost:1,bad=ftp://nowhere,=http://nameless",
                    "heimdall.auth.token", "the-hub-token-is-long-enough",
                    "heimdall.hub.token", "the-hub-token-is-long-enough");
        }
    }

    @Test
    void comparesTheInstances() {
        given().header("Authorization", "Bearer the-hub-token-is-long-enough").get("/sample/hello?name=hub").then().statusCode(200);
        given().header("Authorization", "Bearer the-hub-token-is-long-enough")
                .get("/heimdall/api/hub").then().statusCode(200)
                .body("enabled", is(true))
                .body("instances.name", contains("gone", "self"))
                .body("instances.find { it.name == 'self' }.status", is("up"))
                .body("instances.find { it.name == 'self' }.url", not(endsWith("/")))
                .body("instances.find { it.name == 'self' }.heapPct", greaterThan(0f))
                .body("instances.find { it.name == 'self' }.threads", greaterThan(0))
                .body("instances.find { it.name == 'self' }.version", notNullValue())
                .body("instances.find { it.name == 'self' }.firingAlerts", notNullValue())
                .body("instances.find { it.name == 'gone' }.status", is("down"))
                .body("instances.find { it.name == 'gone' }.heapPct", nullValue());
    }
}
