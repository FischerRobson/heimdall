package com.fischer.heimdall.ui;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * A host app with quarkus.http.root-path moves every route — Heimdall's API, its
 * WebSocket and the dashboard — under that prefix. Nothing may assume "/heimdall".
 */
@QuarkusTest
@TestProfile(RootPathTest.Profile.class)
class RootPathTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("quarkus.http.root-path", "/app");
        }
    }

    @Test
    void apiAnswersUnderTheRootPath() {
        given().basePath("/").get("/app/heimdall/api/health")
                .then().statusCode(200).body("status", equalTo("UP"));
    }

    @Test
    void bareDashboardPathRedirectsInsideTheRootPath() {
        String location = given().basePath("/").redirects().follow(false)
                .get("/app/heimdall")
                .then().statusCode(anyOf(is(301), is(302), is(303), is(307), is(308)))
                .extract().header("Location");

        URI resolved = URI.create("http://host/app/heimdall").resolve(location);
        assertEquals("/app/heimdall/", resolved.getPath());
    }

    @Test
    void dashboardIsServedWithRelativeAssetUrls() {
        given().basePath("/").get("/app/heimdall/")
                .then().statusCode(200)
                .body(containsString("<div id=\"root\">"))
                // an absolute "/heimdall/assets/..." would miss the root path
                .body(not(containsString("\"/heimdall/")));
    }
}
