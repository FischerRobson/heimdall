package com.fischer.heimdall.errors;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class ErrorsApiTest {

    @BeforeEach
    void clear() {
        given().delete("/heimdall/api/errors").then().statusCode(204);
    }

    @Test
    void aFailingRequestIsOneGroupAtTheApplicationFrame() {
        given().get("/sample/boom").then().statusCode(500);
        given().get("/sample/boom").then().statusCode(500);

        List<Map<String, Object>> groups = given().get("/heimdall/api/errors").then().statusCode(200)
                .extract().jsonPath().getList("");
        // the exception crosses SampleService, SampleResource, the trace and Quarkus' log
        // line: one group, counted once per request
        Map<String, Object> boom = groups.stream()
                .filter(g -> String.valueOf(g.get("location")).startsWith("sample.SampleService.fail"))
                .findFirst().orElseThrow(() -> new AssertionError("no group at SampleService.fail: " + groups));
        assertEquals(2, ((Number) boom.get("count")).intValue());
        assertEquals(2, ((Number) boom.get("lastMinute")).intValue());
        assertTrue(((List<?>) boom.get("sources")).contains("method"));
        assertEquals(2, ((List<?>) boom.get("traceIds")).size());
        assertFalse(((List<?>) boom.get("stack")).isEmpty());
        assertEquals(1, groups.stream().filter(g -> g.get("type").equals(boom.get("type"))).count());
    }

    @Test
    void errorLogsWithAThrowableCountAndSecretsAreMasked() {
        given().get("/sample/logged-error").then().statusCode(200);

        given().get("/heimdall/api/errors").then().statusCode(200)
                .body("find { it.type == 'java.lang.IllegalArgumentException' }.sources", hasItem("log"))
                .body("find { it.type == 'java.lang.IllegalArgumentException' }.location", startsWith("sample.SampleResource.loggedError"))
                .body("find { it.type == 'java.lang.IllegalArgumentException' }.message", not(containsString("hunter2")));
    }

    @Test
    void a500WithoutAnExceptionIsGroupedByRoute() {
        given().get("/sample/unavailable").then().statusCode(500);

        given().get("/heimdall/api/errors").then().statusCode(200)
                .body("find { it.type == 'HTTP 500' }.location", is("GET /sample/unavailable"))
                .body("find { it.type == 'HTTP 500' }.sources", contains("trace"));
    }

    @Test
    void clientErrorsAreNotErrors() {
        given().get("/sample/items/0").then().statusCode(404);
        given().get("/heimdall/api/errors").then().statusCode(200).body("size()", is(0));
    }

    @Test
    void newErrorsBecomeEvents() {
        given().get("/sample/boom").then().statusCode(500);
        given().get("/heimdall/api/events").then().statusCode(200)
                .body("type", hasItems("startup", "error"))
                .body("find { it.type == 'error' }.message", containsString("SampleService.fail"));
    }

    @Test
    void locationSkipsFrameworkFrames() {
        StackTraceElement[] frames = {
                new StackTraceElement("java.util.Objects", "requireNonNull", "Objects.java", 1),
                new StackTraceElement("com.acme.Orders_Subclass", "create", null, -1),
                new StackTraceElement("com.acme.Orders", "create", "Orders.java", 42),
        };
        assertEquals("com.acme.Orders.create:42", ErrorRegistry.location(frames));
        assertEquals("(no stack)", ErrorRegistry.location(new StackTraceElement[0]));
    }
}
