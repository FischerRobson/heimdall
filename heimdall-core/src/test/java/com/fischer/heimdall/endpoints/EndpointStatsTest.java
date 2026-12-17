package com.fischer.heimdall.endpoints;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class EndpointStatsTest {
    @Inject
    EndpointStatsRegistry registry;

    @BeforeEach
    void reset() {
        registry.reset();
    }

    @Test
    void callsAddUpUnderTheRouteTemplate() {
        given().get("/sample/items/1").then().statusCode(200);
        given().get("/sample/items/2").then().statusCode(200);
        given().get("/sample/items/0").then().statusCode(404);

        EndpointStatsView items = endpoint("GET", "/sample/items/{id}");
        assertEquals(3, items.getCalls());
        assertEquals(1, items.getClientErrors());
        assertEquals(0, items.getServerErrors());
        assertEquals(0, items.getErrorRatePct());
        assertTrue(items.getP50Ms() > 0);
        assertTrue(items.getP50Ms() <= items.getP95Ms() && items.getP95Ms() <= items.getP99Ms());
        assertTrue(items.getRequestsPerSecond() > 0);
    }

    @Test
    void unhandledExceptionsCountAsServerErrors() {
        given().get("/sample/boom").then().statusCode(500);
        given().get("/sample/hello?name=x").then().statusCode(200);

        EndpointStatsView boom = endpoint("GET", "/sample/boom");
        assertEquals(1, boom.getServerErrors());
        assertEquals(100.0, boom.getErrorRatePct());
        assertEquals(0, endpoint("GET", "/sample/hello").getServerErrors());
    }

    @Test
    void heimdallOwnEndpointsAreNotCounted() {
        given().get("/heimdall/api/metrics").then().statusCode(200);
        assertTrue(registry.snapshot().stream().noneMatch(e -> e.getRoute().startsWith("/heimdall")));
    }

    @Test
    void endpointAndReset() {
        given().get("/sample/items/5").then().statusCode(200);

        given().get("/heimdall/api/endpoints/stats")
                .then().statusCode(200)
                .body("endpoints.route", hasItem("/sample/items/{id}"))
                .body("endpoints.find { it.route == '/sample/items/{id}' }.httpMethod", equalTo("GET"))
                .body("endpoints.find { it.route == '/sample/items/{id}' }.calls", is(1));

        given().delete("/heimdall/api/endpoints/stats").then().statusCode(204);
        given().get("/heimdall/api/endpoints/stats").then().body("endpoints.size()", is(0));
    }

    @Test
    void traceCarriesTheRoute() {
        given().get("/sample/items/7").then().statusCode(200);
        given().get("/heimdall/api/traces")
                .then().body("find { it.path.endsWith('/sample/items/7') }.route", equalTo("/sample/items/{id}"))
                .body("find { it.path.endsWith('/sample/items/7') }.startNanos", nullValue());
    }

    @Test
    void templatesJoinAndDropRegexes() {
        assertEquals("/orders/{id}", RouteTemplates.join("/orders", "{id: \\d+}"));
        assertEquals("/orders/{id}/lines", RouteTemplates.join("orders/", "/{id}/lines/"));
        assertEquals("/", RouteTemplates.join("/", null));
        assertEquals("/a/{x}/{y}", RouteTemplates.join("/a", "{x : [a-z]+}/{y}"));
    }

    private EndpointStatsView endpoint(String method, String route) {
        return registry.snapshot().stream()
                .filter(e -> e.getHttpMethod().equals(method) && e.getRoute().equals(route))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no stats for " + method + " " + route + ": " + registry.snapshot()));
    }
}
