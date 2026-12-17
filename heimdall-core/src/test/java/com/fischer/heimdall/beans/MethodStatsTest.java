package com.fischer.heimdall.beans;

import com.fischer.heimdall.tracing.TraceContext;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sample.SampleService;

import java.util.List;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class MethodStatsTest {
    @Inject
    MethodStatsRegistry registry;

    @Inject
    TraceContext traceContext;

    @Inject
    SampleService sampleService;

    @BeforeEach
    void reset() {
        registry.reset();
    }

    @Test
    void countsCallsWithoutActiveTrace() {
        assertFalse(traceContext.hasActiveTrace());

        sampleService.greet("a", "x");
        sampleService.greet("b", "x");

        MethodStatsView greet = method("sample.SampleService", "greet");
        assertEquals(2, greet.getCalls());
        assertEquals(0, greet.getErrors());
        assertEquals(MethodStats.Health.ok, greet.getHealth());
        assertTrue(greet.getLastCalledAt() > 0);
        assertTrue(greet.getMinMs() <= greet.getMaxMs());
    }

    @Test
    void errorsMarkMethodAndBeanUnhealthy() {
        sampleService.greet("a", "x");
        assertThrows(IllegalStateException.class, sampleService::fail);
        assertThrows(AssertionError.class, sampleService::failWithError);

        BeanStatsView bean = bean("sample.SampleService");
        assertEquals(3, bean.getCalls());
        assertEquals(2, bean.getErrors());
        assertEquals(MethodStats.Health.error, bean.getHealth());

        assertEquals(MethodStats.Health.error, bean.getMethods().get(0).getHealth());

        assertEquals("IllegalStateException: boom", method("sample.SampleService", "fail").getLastError());
        assertEquals("AssertionError", method("sample.SampleService", "failWithError").getLastError());
    }

    @Test
    void slowHealthAboveThreshold() {
        MethodStats stats = new MethodStats();
        stats.record(30_000_000, null);

        assertEquals(MethodStats.Health.slow, stats.snapshot("m", 10).getHealth());
        assertEquals(MethodStats.Health.ok, stats.snapshot("m", 50).getHealth());
        assertEquals(30.0, stats.snapshot("m", 50).getAvgMs());
    }

    @Test
    void clientErrorsAreNotFailures() {
        sampleService.find(1);
        assertThrows(jakarta.ws.rs.NotFoundException.class, () -> sampleService.find(0));

        MethodStatsView find = method("sample.SampleService", "find");
        assertEquals(2, find.getCalls());
        assertEquals(0, find.getErrors());
        assertNull(find.getLastError());
        assertEquals(MethodStats.Health.ok, find.getHealth());
    }

    @Test
    void percentilesAndRecentRate() {
        MethodStats stats = new MethodStats();
        for (int i = 1; i <= 100; i++) stats.record(i * 1_000_000L, null);

        MethodStatsView view = stats.snapshot("m", 500);

        assertEquals(50, view.getP50Ms(), 50 * 0.15);
        assertEquals(95, view.getP95Ms(), 95 * 0.15);
        assertEquals(99, view.getP99Ms(), 99 * 0.15);
        assertTrue(view.getP99Ms() <= view.getMaxMs());
        assertTrue(view.getCallsPerSecond() > 0);
        assertEquals(0, view.getRecentErrorRatePct());
    }

    @Test
    void healthFollowsTheRecentErrorRate() {
        MethodStats stats = new MethodStats();
        for (int i = 0; i < 99; i++) stats.record(1_000_000, null);
        stats.record(1_000_000, new IllegalStateException("x"));

        assertEquals(MethodStats.Health.ok, stats.snapshot("m", 500, 5).getHealth());
        assertEquals(MethodStats.Health.error, stats.snapshot("m", 500, 0.5).getHealth());
        assertEquals(1, stats.snapshot("m", 500).getErrors());
    }

    @Test
    void heimdallOwnBeansAreNotCounted() {
        given().get("/heimdall/api/beans/graph").then().statusCode(200);

        assertTrue(registry.snapshot().stream().noneMatch(b -> b.getId().startsWith("com.fischer.heimdall.")));
    }

    @Test
    void statsEndpointAndReset() {
        given().queryParam("name", "ana").get("/sample/hello").then().statusCode(200);

        given().get("/heimdall/api/beans/stats")
                .then()
                .statusCode(200)
                .body("slowThresholdMs", is(500))

                .body("beans.id", hasItems("sample.SampleResource", "sample.SampleService"))
                .body("beans.find { it.id == 'sample.SampleService' }.methods[0].method", equalTo("greet"))
                .body("beans.find { it.id == 'sample.SampleService' }.health", equalTo("ok"));

        given().delete("/heimdall/api/beans/stats").then().statusCode(204);
        given().get("/heimdall/api/beans/stats").then().body("beans.size()", is(0));
    }

    private BeanStatsView bean(String id) {
        return registry.snapshot().stream()
                .filter(b -> b.getId().equals(id))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no stats for " + id));
    }

    private MethodStatsView method(String beanId, String method) {
        List<MethodStatsView> methods = bean(beanId).getMethods();
        return methods.stream()
                .filter(m -> m.getMethod().equals(method))
                .findFirst()
                .orElseThrow(() -> new AssertionError("no stats for " + beanId + "#" + method));
    }
}
