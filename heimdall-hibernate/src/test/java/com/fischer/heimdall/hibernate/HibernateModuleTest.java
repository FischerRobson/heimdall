package com.fischer.heimdall.hibernate;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class HibernateModuleTest {

    @BeforeEach
    void reset() {
        given().delete("/heimdall/api/errors").then().statusCode(204);
        given().delete("/heimdall/api/database").then().statusCode(204);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> traceOf(String path) throws InterruptedException {
        for (int i = 0; i < 50; i++) {
            List<Map<String, Object>> traces = given().get("/heimdall/api/traces").then().extract().jsonPath().getList("");
            for (Map<String, Object> t : traces) if (path.equals(t.get("path"))) return t;
            Thread.sleep(100);
        }
        throw new AssertionError("no trace for " + path);
    }

    @Test
    @SuppressWarnings("unchecked")
    void statementsAreSpansWithTheirTime() throws Exception {
        given().get("/library/joined").then().statusCode(200).body("size()", is(6));
        Map<String, Object> trace = traceOf("/library/joined");
        List<Map<String, Object>> sql = ((List<Map<String, Object>>) trace.get("spans")).stream()
                .filter(s -> "sql".equals(s.get("layer"))).toList();
        assertEquals(1, sql.size(), "one join query: " + sql);
        assertTrue(String.valueOf(sql.get(0).get("methodName")).startsWith("select"));
        Map<String, String> tags = (Map<String, String>) sql.get(0).get("tags");
        assertNotNull(tags.get("timeUs"), "timed by SqlTimingListener: " + tags);
        assertTrue(((List<?>) trace.get("warnings")).isEmpty());
    }

    @Test
    void nPlusOneIsFlaggedOnTheTraceAndAsAWarning() throws Exception {
        given().get("/library/n-plus-one").then().statusCode(200).body("size()", is(6));
        Map<String, Object> trace = traceOf("/library/n-plus-one");
        assertTrue(String.valueOf(trace.get("warnings")).contains("N+1: the same select ran 6 times"), String.valueOf(trace.get("warnings")));

        given().get("/heimdall/api/errors").then().statusCode(200)
                .body("find { it.type == 'N+1 query' }.kind", is("warning"))
                .body("find { it.type == 'N+1 query' }.location", startsWith("GET /library/n-plus-one · select"))
                .body("find { it.type == 'N+1 query' }.traceIds", hasItem(trace.get("id")));
    }

    @Test
    void literalsNeverShow() throws Exception {
        given().get("/library/by-title").then().statusCode(200);
        Map<String, Object> trace = traceOf("/library/by-title");
        assertFalse(String.valueOf(trace.get("spans")).contains("Secret Title"), String.valueOf(trace.get("spans")));
        given().get("/heimdall/api/database").then().body("mostFrequent.sql", everyItem(not(containsString("Secret"))));
    }

    @Test
    void databasePageNumbers() {
        given().get("/library/n-plus-one").then().statusCode(200);
        given().get("/heimdall/api/database").then().statusCode(200)
                .body("statisticsEnabled", is(true))
                .body("timed", is(true))
                .body("hibernate.entitiesLoaded", greaterThanOrEqualTo(6))
                .body("hibernate.transactions", greaterThan(0))
                .body("mostFrequent[0].count", is(6))
                .body("statementsLastMinute", greaterThanOrEqualTo(7));
    }
}
