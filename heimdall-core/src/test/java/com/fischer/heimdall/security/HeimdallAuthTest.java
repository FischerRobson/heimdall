package com.fischer.heimdall.security;

import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.junit.QuarkusTestProfile;
import io.quarkus.test.junit.TestProfile;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

/** heimdall.auth.token set: the API and the WebSocket need it, the dashboard files don't. */
@QuarkusTest
@TestProfile(HeimdallAuthTest.Profile.class)
class HeimdallAuthTest {

    static final String TOKEN = "s3cret-token";

    public static class Profile implements QuarkusTestProfile {
        @Override
        public Map<String, String> getConfigOverrides() {
            return Map.of("heimdall.auth.token", TOKEN);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"/heimdall/api/metrics", "/heimdall/api/traces", "/heimdall/api/features",
            "/heimdall/api/metrics/heapdump", "/heimdall/ws/metrics",
            // matrix parameters and doubled slashes: JAX-RS ignores them, the guard must too
            "/heimdall/api;x=1/metrics", "/heimdall;x/api/metrics", "/heimdall//api/metrics",
            "/heimdall/api/metrics;x", "/heimdall/ws;x/metrics", "/heimdall/api/auth;x/../metrics"})
    void dataNeedsTheToken(String path) {
        given().urlEncodingEnabled(false).get(path).then().statusCode(401);
    }

    @Test
    void bearerTokenIsAccepted() {
        given().header("Authorization", "Bearer " + TOKEN).get("/heimdall/api/metrics")
                .then().statusCode(200);
        given().header("Authorization", "bearer " + TOKEN).get("/heimdall/api/metrics")
                .then().statusCode(200);
    }

    @Test
    void wrongBearerTokenIsRefused() {
        given().header("Authorization", "Bearer nope").get("/heimdall/api/metrics")
                .then().statusCode(401);
    }

    @Test
    void dashboardFilesStayPublicToShowTheLogin() {
        given().get("/heimdall/").then().statusCode(200);
    }

    @Test
    void loginSetsASessionCookieThatOpensTheApi() {
        given().get("/heimdall/api/auth/status")
                .then().statusCode(200)
                .body("required", is(true))
                .body("authenticated", is(false));

        String session = given().contentType(ContentType.JSON).body(Map.of("token", TOKEN))
                .post("/heimdall/api/auth/login")
                .then().statusCode(204)
                .cookie(SessionTokens.COOKIE, notNullValue())
                .extract().cookie(SessionTokens.COOKIE);

        // a random session id, never the token itself
        assertNotEquals(TOKEN, session);
        assertFalse(session.contains(TOKEN));

        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/metrics")
                .then().statusCode(200);
        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/auth/status")
                .then().body("authenticated", is(true));
    }

    @Test
    void sessionCookieIsHttpOnlyAndStrict() {
        String setCookie = given().contentType(ContentType.JSON).body(Map.of("token", TOKEN))
                .post("/heimdall/api/auth/login")
                .then().statusCode(204)
                .extract().header("Set-Cookie");
        assertTrue(setCookie.contains("HttpOnly"), setCookie);
        assertTrue(setCookie.toLowerCase().contains("samesite=strict"), setCookie);
        assertTrue(setCookie.contains("Path=/heimdall"), setCookie);
        assertTrue(setCookie.contains("Max-Age=43200"), "expires with the session (12h): " + setCookie);
    }

    @Test
    void wrongLoginIsRefused() {
        given().contentType(ContentType.JSON).body(Map.of("token", "guess"))
                .post("/heimdall/api/auth/login")
                .then().statusCode(401)
                .header("Set-Cookie", nullValue());
    }

    @Test
    void forgedCookieIsRefused() {
        given().cookie(SessionTokens.COOKIE, TOKEN).get("/heimdall/api/metrics").then().statusCode(401);
    }

    @Test
    void logoutClearsTheCookie() {
        given().post("/heimdall/api/auth/logout")
                .then().statusCode(204)
                .header("Set-Cookie", containsString("Max-Age=0"));
    }

    @Test
    void logoutEndsTheSessionOnTheServer() {
        String session = given().contentType(ContentType.JSON).body(Map.of("token", TOKEN))
                .post("/heimdall/api/auth/login")
                .then().statusCode(204).extract().cookie(SessionTokens.COOKIE);
        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/metrics").then().statusCode(200);

        given().cookie(SessionTokens.COOKIE, session).post("/heimdall/api/auth/logout").then().statusCode(204);
        // a copy of the cookie kept elsewhere no longer works
        given().cookie(SessionTokens.COOKIE, session).get("/heimdall/api/metrics").then().statusCode(401);
    }

    @Test
    void hostAppRoutesNeedNoToken() {
        given().get("/sample/hello?name=x").then().statusCode(200);
    }
}
