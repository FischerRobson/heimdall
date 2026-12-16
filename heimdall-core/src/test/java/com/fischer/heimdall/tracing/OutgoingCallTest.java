package com.fischer.heimdall.tracing;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class OutgoingCallTest {

    private static final String TRACE_ID = "4bf92f3577b34da6a3ce929d0e0e4736";

    @Test
    void anOutgoingCallIsASpanAndCarriesTheTraceId() throws Exception {
        String seen = given().header("traceparent", "00-" + TRACE_ID + "-00f067aa0ba902b7-01")
                .get("/sample/outgoing").then().statusCode(200).extract().asString();

        // the called service got this request's trace id, with a new span id
        assertTrue(seen.matches("00-" + TRACE_ID + "-[0-9a-f]{16}-01"), seen);

        Map<String, Object> trace = traceOf("/sample/outgoing");
        assertEquals(TRACE_ID, trace.get("traceId"));
        assertEquals("00f067aa0ba902b7", trace.get("parentSpanId"));
        @SuppressWarnings("unchecked")
        Map<String, Object> call = ((List<Map<String, Object>>) trace.get("spans")).stream()
                .filter(s -> "http-client".equals(s.get("layer"))).findFirst()
                .orElseThrow(() -> new AssertionError("no http-client span: " + trace.get("spans")));
        assertEquals("GET /sample/traceparent", call.get("methodName"));
        assertTrue(String.valueOf(call.get("className")).startsWith("http://localhost:"));
        @SuppressWarnings("unchecked")
        Map<String, String> tags = (Map<String, String>) call.get("tags");
        assertEquals("200", tags.get("status"));
        assertFalse(String.valueOf(call).contains("secret-token"), "the query string is not kept");
        assertTrue(seen.contains(tags.get("spanId")), "the span id sent is the one recorded");

        // and the called side's own trace shares the trace id
        assertEquals(TRACE_ID, traceOf("/sample/traceparent").get("traceId"));
    }

    @Test
    void withoutAnIncomingTraceparentATraceIdIsMadeUp() {
        given().get("/sample/hello?name=x").then().statusCode(200);
        String traceId = String.valueOf(traceOf("/sample/hello").get("traceId"));
        assertTrue(traceId.matches("[0-9a-f]{32}"), traceId);
    }

    @Test
    void anInvalidTraceparentIsIgnored() {
        given().header("traceparent", "00-" + "0".repeat(32) + "-00f067aa0ba902b7-01").get("/sample/hello?name=y")
                .then().statusCode(200);
        assertNotEquals("0".repeat(32), traceOf("/sample/hello").get("traceId"));
    }

    private static Map<String, Object> traceOf(String path) {
        // traces are registered when the response ends: give it a moment
        for (int i = 0; i < 50; i++) {
            List<Map<String, Object>> traces = given().get("/heimdall/api/traces").then().extract().jsonPath().getList("");
            for (Map<String, Object> t : traces) {
                if (path.equals(t.get("path"))) return t;
            }
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }
        throw new AssertionError("no trace for " + path);
    }
}
