package com.fischer.heimdall.diagnostics;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class DiagnosticsApiTest {

    @Test
    void classHistogramCountsTheHeap() {
        given().post("/heimdall/api/diagnostics/histogram?top=50")
                .then().statusCode(200)
                .body("live", is(false))
                .body("top.size()", is(50))
                .body("classes", greaterThan(50))
                .body("totalBytes", greaterThan(0))
                .body("top.className", hasItem("java.lang.String"));
    }

    @Test
    void liveHistogramRunsAGcFirst() {
        given().post("/heimdall/api/diagnostics/histogram?live=true&top=5")
                .then().statusCode(200).body("live", is(true)).body("top.size()", is(5));
    }

    @Test
    void vmFlagsAndMaskedCommandLine() {
        given().get("/heimdall/api/diagnostics/vm")
                .then().statusCode(200)
                .body("flags.name", hasItem("MaxHeapSize"))
                .body("garbageCollectors.size()", greaterThan(0))
                .body("availableProcessors", greaterThan(0))
                // the test profile turns config on
                .body("inputArguments", notNullValue());
    }

    @Test
    void nativeMemoryTellsWhetherItIsTracked() {
        given().get("/heimdall/api/diagnostics/native-memory")
                .then().statusCode(200).body("enabled", notNullValue());
    }

    @Test
    void threadDumpSeesVirtualThreads() throws Exception {
        try (ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor()) {
            for (int i = 0; i < 20; i++) {
                executor.submit(() -> {
                    Thread.sleep(3000);
                    return null;
                });
            }
            TimeUnit.MILLISECONDS.sleep(200);
            given().post("/heimdall/api/diagnostics/virtual-threads")
                    .then().statusCode(200)
                    .body("virtualThreads", greaterThanOrEqualTo(20))
                    .body("stacks[0].count", greaterThanOrEqualTo(20))
                    .body("stacks[0].virtual", is(true));
            executor.shutdownNow();
        }
    }

    @Test
    void fullThreadDumpDownloads() throws Exception {
        byte[] body = given().post("/heimdall/api/diagnostics/virtual-threads/download")
                .then().statusCode(200)
                .header("Content-Disposition", containsString(".json"))
                .extract().asByteArray();
        var dump = new com.fasterxml.jackson.databind.ObjectMapper().readTree(body);
        org.junit.jupiter.api.Assertions.assertTrue(dump.path("threadDump").path("threadContainers").size() > 0);
    }
}
