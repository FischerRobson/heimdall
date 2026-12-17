package com.example.it;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.path.json.JsonPath;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

/** Runs in JVM mode; NativeExtensionIT runs it against the native image. */
@QuarkusTest
public class ExtensionTest {

    @Test
    public void theExtensionIsInstalled() {
        given().get("/heimdall/api/health").then().statusCode(200).body("status", is("UP"));
        given().get("/heimdall/").then().statusCode(200).body(containsString("<div id=\"root\">"));
    }

    @Test
    public void routeTemplatesComeFromTheBuild() {
        given().get("/items/42").then().statusCode(200);
        given().get("/items/search?q=a&q=b").then().statusCode(200).body("terms", is(2));
        given().get("/heimdall/api/endpoints/stats").then().statusCode(200)
                .body("endpoints.route", hasItems("/items/{id}", "/items/search"));
    }

    @Test
    @SuppressWarnings("unchecked")
    public void includeBindsTheInterceptorWithoutTheAnnotation() throws Exception {
        given().get("/items/7").then().statusCode(200);
        Map<String, Object> trace = null;
        for (int i = 0; i < 50 && trace == null; i++) {
            List<Map<String, Object>> traces = given().get("/heimdall/api/traces").then().extract().jsonPath().getList("");
            trace = traces.stream().filter(t -> "/items/7".equals(t.get("path"))).findFirst().orElse(null);
            if (trace == null) Thread.sleep(100);
        }
        assertNotNull(trace, "a trace for /items/7");
        List<Map<String, Object>> spans = (List<Map<String, Object>>) trace.get("spans");
        assertTrue(spans.stream().anyMatch(s -> "PriceHandler".equals(s.get("className"))
                && "price".equals(s.get("methodName"))), "PriceHandler is a span: " + spans);
        assertTrue(spans.stream().noneMatch(s -> String.valueOf(s.get("className")).endsWith("StockService")),
                "StockService is not: " + spans);
    }

    @Test
    public void theBeanGraphComesFromTheBuild() {
        JsonPath graph = given().get("/heimdall/api/beans/graph").then().statusCode(200).extract().jsonPath();
        assertTrue(graph.getList("nodes.id").contains("com.example.it.ItemResource"), String.valueOf(graph.getList("nodes.id")));
        List<Map<String, String>> edges = graph.getList("edges");
        assertTrue(edges.stream().anyMatch(e -> "com.example.it.ItemResource".equals(e.get("from"))
                && "com.example.it.PriceHandler".equals(e.get("to"))), String.valueOf(edges));
        assertTrue(graph.getList("nodes.id").stream().noneMatch(id -> String.valueOf(id).startsWith("com.fischer.heimdall.")));
    }
}
