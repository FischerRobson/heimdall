package com.fischer.heimdall.security;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class HeimdallGuardTest {
    @ParameterizedTest
    @ValueSource(strings = {"/heimdall/api/metrics", "/heimdall/api/metrics/heapdump", "/heimdall/",
            "/heimdall/ws/metrics"})
    void crossSiteRequestsAreRefused(String path) {
        given().header("Sec-Fetch-Site", "cross-site").redirects().follow(false)
                .get(path)
                .then().statusCode(403);
    }

    @Test
    void sameSiteIsRefusedToo() {
        given().header("Sec-Fetch-Site", "same-site").get("/heimdall/api/metrics")
                .then().statusCode(403);
    }

    @Test
    void crossSitePostIsRefused() {
        given().header("Sec-Fetch-Site", "cross-site").post("/heimdall/api/metrics/gc")
                .then().statusCode(403);
    }

    @ParameterizedTest
    @ValueSource(strings = {"same-origin", "none"})
    void theDashboardItselfAndTypedUrlsAreAllowed(String site) {
        given().header("Sec-Fetch-Site", site).get("/heimdall/api/metrics")
                .then().statusCode(200);
    }

    @Test
    void clientsWithoutFetchMetadataAreAllowed() {
        given().get("/heimdall/api/metrics").then().statusCode(200);
    }

    @Test
    void matrixParametersDontSkipTheCheck() {
        given().urlEncodingEnabled(false).header("Sec-Fetch-Site", "cross-site")
                .get("/heimdall;x/api/metrics").then().statusCode(403);
    }

    @Test
    void anotherOriginIsRefusedWhenFetchMetadataIsMissing() {
        given().header("Origin", "http://evil.example").post("/heimdall/api/threads/dump")
                .then().statusCode(403);
        given().header("Origin", "null").get("/heimdall/api/metrics").then().statusCode(403);
    }

    @Test
    void ownOriginIsAllowed() {
        given().header("Origin", "http://localhost:" + io.restassured.RestAssured.port)
                .get("/heimdall/api/metrics").then().statusCode(200);
    }

    @Test
    void hostAppRoutesAreNotAffected() {
        given().header("Sec-Fetch-Site", "cross-site").get("/sample/hello?name=x")
                .then().statusCode(200).body(equalTo("hello x"));
    }

    @Test
    void capturingAThreadDumpNeedsPost() {
        given().get("/heimdall/api/threads/dump").then().statusCode(405);
        given().post("/heimdall/api/threads/dump").then().statusCode(200);
    }
}
