package com.fischer.heimdall.security;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@TestProfile(ApplicationSecurityTest.ApplicationSecurity.class)
class ApplicationSecurityTest {

    public static class ApplicationSecurity implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of(
                    "heimdall.auth.mode", "quarkus-security",
                    "heimdall.auth.roles.admin", "ops, sre",
                    "heimdall.auth.roles.read", "dev",
                    // ignored in this mode
                    "heimdall.auth.token", "a-token-that-must-not-work-here");
        }
    }

    @Test
    void anonymousCallersAreAskedToSignIn() {
        given().get("/heimdall/api/metrics").then().statusCode(401)
                .body("message", containsString("Sign in to the application"));
        given().header("Authorization", "Bearer a-token-that-must-not-work-here")
                .get("/heimdall/api/metrics").then().statusCode(401);
        // the dashboard's files stay public
        given().get("/heimdall/").then().statusCode(200);
        given().get("/heimdall/api/auth/status").then().statusCode(200)
                .body("mode", is("quarkus-security"))
                .body("authenticated", is(false))
                .body("user", nullValue());
    }

    @Test
    void rolesMapToHeimdallRoles() {
        given().header("X-Test-User", "dana:dev").get("/heimdall/api/metrics").then().statusCode(200);
        given().header("X-Test-User", "dana:dev").get("/heimdall/api/features").then().body("admin", is(false));
        given().header("X-Test-User", "dana:dev").delete("/heimdall/api/endpoints/stats").then().statusCode(403)
                .body("message", containsString("heimdall.auth.roles.admin"));

        given().header("X-Test-User", "sam:sre").delete("/heimdall/api/endpoints/stats").then().statusCode(204);
        given().header("X-Test-User", "olga:ops,dev").get("/heimdall/api/features").then().body("admin", is(true));

        given().header("X-Test-User", "eve:marketing").get("/heimdall/api/metrics").then().statusCode(403)
                .body("message", containsString("no Heimdall role"));
        given().header("X-Test-User", "eve:marketing").get("/heimdall/api/auth/status").then()
                .body("authenticated", is(false))
                .body("user", is("eve"));
        given().header("X-Test-User", "dana:dev").get("/heimdall/api/auth/status").then()
                .body("authenticated", is(true))
                .body("role", is("read"))
                .body("user", is("dana"));
    }

    @Test
    void theAuditNamesTheUserAndTheTokenLoginIsOff() {
        given().header("X-Test-User", "sam:sre").delete("/heimdall/api/endpoints/stats").then().statusCode(204);
        given().header("X-Test-User", "sam:sre").get("/heimdall/api/audit").then().statusCode(200)
                .body("find { it.path == '/heimdall/api/endpoints/stats' }.actor", is("sam"));
        given().contentType("application/json").body("{\"token\":\"a-token-that-must-not-work-here\"}")
                .post("/heimdall/api/auth/login").then().statusCode(409);
    }

    @Test
    void aPostBodyStillArrivesAfterTheAsyncSignIn() {
        // the request is paused while the identity is worked out: the body must not be lost
        given().header("X-Test-User", "sam:sre").contentType("application/json").body("{\"level\":\"DEBUG\"}")
                .put("/heimdall/api/logs/loggers/com.example.async").then().statusCode(200).body("level", is("DEBUG"));
        given().header("X-Test-User", "sam:sre").get("/heimdall/api/logs/loggers").then()
                .body("loggers.find { it.name == 'com.example.async' }.level", is("DEBUG"));
    }
}
