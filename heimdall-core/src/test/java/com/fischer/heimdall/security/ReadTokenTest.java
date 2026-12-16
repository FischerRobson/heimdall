package com.fischer.heimdall.security;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

/** heimdall.auth.read-token: every page, no action. */
@QuarkusTest
@TestProfile(ReadTokenTest.Profile.class)
class ReadTokenTest {

    static final String ADMIN = "admin-token-0123456789";
    static final String READ = "read-token-0123456789";

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("heimdall.auth.token", ADMIN, "heimdall.auth.read-token", READ);
        }
    }

    private static io.restassured.specification.RequestSpecification as(String token) {
        return given().header("Authorization", "Bearer " + token);
    }

    @ParameterizedTest
    @CsvSource({"GET,/heimdall/api/metrics", "GET,/heimdall/api/traces", "GET,/heimdall/api/errors",
            "GET,/heimdall/api/threads/dumps", "GET,/heimdall/api/config"})
    void readTokenReads(String method, String path) {
        as(READ).request(method, path).then().statusCode(200);
    }

    @ParameterizedTest
    @CsvSource({"POST,/heimdall/api/metrics/gc", "GET,/heimdall/api/metrics/heapdump",
            "POST,/heimdall/api/threads/dump", "DELETE,/heimdall/api/errors", "GET,/heimdall/api/audit",
            "GET,/heimdall/api/incident", "POST,/heimdall/api/diagnostics/histogram",
            "GET,/heimdall/api/profiling/recording/download", "POST,/heimdall;x/api/metrics/gc"})
    void readTokenCannotAct(String method, String path) {
        as(READ).urlEncodingEnabled(false).request(method, path).then().statusCode(403)
                .body("message", containsString("admin token"));
    }

    @Test
    void adminTokenActsAndTheAuditKeepsWhoTried() {
        as(READ).post("/heimdall/api/metrics/gc").then().statusCode(403);
        as(ADMIN).post("/heimdall/api/metrics/gc").then().statusCode(200);

        as(ADMIN).get("/heimdall/api/audit").then().statusCode(200)
                .body("find { it.role == 'read' && it.path == '/heimdall/api/metrics/gc' }.status", is(403))
                .body("find { it.role == 'admin' && it.path == '/heimdall/api/metrics/gc' }.status", is(200))
                .body("find { it.role == 'admin' }.actor", is("bearer token"))
                .body("find { it.role == 'admin' }.method", is("POST"));
    }

    @Test
    void aReadSessionKnowsItsRoleAndSeesActionsOff() {
        String session = given().contentType(ContentType.JSON).body("{\"token\":\"" + READ + "\"}")
                .post("/heimdall/api/auth/login").then().statusCode(204)
                .extract().cookie(SessionTokens.COOKIE);

        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/auth/status").then()
                .body("authenticated", is(true)).body("role", is("read"));
        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/features").then()
                .body("admin", is(false))
                .body("'heap-dump'", is(false))
                .body("'log-levels'", is(false))
                .body("config", is(true));
        given().cookie(SessionTokens.COOKIE, session).post("/heimdall/api/metrics/gc").then().statusCode(403);

        // the login itself is in the audit, without the session id
        as(ADMIN).get("/heimdall/api/audit").then()
                .body("find { it.path == '/heimdall/api/auth/login' }.status", is(204))
                .body("actor", not(hasItem(containsString(session))));
    }

    @Test
    void adminSessionSeesActions() {
        String session = given().contentType(ContentType.JSON).body("{\"token\":\"" + ADMIN + "\"}")
                .post("/heimdall/api/auth/login").then().statusCode(204)
                .extract().cookie(SessionTokens.COOKIE);
        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/features").then()
                .body("admin", is(true)).body("'heap-dump'", is(true));
        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/auth/status").then().body("role", is("admin"));
    }
}
