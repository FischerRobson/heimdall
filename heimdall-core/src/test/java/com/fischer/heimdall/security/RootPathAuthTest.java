package com.fischer.heimdall.security;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;

/** An application with quarkus.http.root-path: the guard must still see Heimdall's paths. */
@QuarkusTest
@TestProfile(RootPathAuthTest.Profile.class)
class RootPathAuthTest {

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("heimdall.auth.token", "s3cret-token", "quarkus.http.root-path", "/app");
        }
    }

    @Test
    void apiUnderTheRootPathNeedsTheToken() {
        given().basePath("").get("/app/heimdall/api/metrics").then().statusCode(401);
        given().basePath("").urlEncodingEnabled(false).get("/app/heimdall;x/api/metrics").then().statusCode(401);
        given().basePath("").header("Authorization", "Bearer s3cret-token")
                .get("/app/heimdall/api/metrics").then().statusCode(200);
    }

    @Test
    void crossSiteIsRefusedUnderTheRootPath() {
        given().basePath("").header("Sec-Fetch-Site", "cross-site")
                .get("/app/heimdall/api/auth/status").then().statusCode(403);
    }
}
