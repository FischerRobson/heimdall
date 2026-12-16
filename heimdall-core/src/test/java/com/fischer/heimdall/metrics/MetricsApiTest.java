package com.fischer.heimdall.metrics;

import com.fischer.heimdall.history.MetricsHistory;
import com.fischer.heimdall.history.MetricsSnapshot;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class MetricsApiTest {

    @Inject
    MetricsHistory metricsHistory;

    @Inject
    MetricsService metricsService;

    @Test
    void historyReturnsCollectedSnapshots() {
        metricsHistory.add(new MetricsSnapshot(metricsService.getMetrics()));

        given().get("/heimdall/api/metrics/history")
                .then()
                .statusCode(200)
                .body("size()", greaterThan(0))
                .body("[0].metrics.memoryInfo.maxAllowed", greaterThan(0f));
    }

    @Test
    void garbageCollectionCanBeTriggered() {
        given().post("/heimdall/api/metrics/gc")
                .then()
                .statusCode(200)
                .body("before.inUsage", notNullValue())
                .body("after.inUsage", notNullValue())
                .body("durationMs", greaterThanOrEqualTo(0));
    }

    @Test
    void heapDumpIsStreamedAsAttachment() throws Exception {
        java.util.Set<java.nio.file.Path> before = heapDumpDirs();
        // streamed straight to a file with the JDK client: the dump is as big as the heap,
        // and RestAssured keeps a copy of every response in memory to print it should a
        // check fail (Quarkus turns that on) — enough to exhaust the test JVM
        java.nio.file.Path download = java.nio.file.Files.createTempFile("heapdump-test", ".hprof");
        try {
            var http = java.net.http.HttpClient.newHttpClient();
            var request = java.net.http.HttpRequest.newBuilder(java.net.URI.create(
                    "http://localhost:" + io.restassured.RestAssured.port + "/heimdall/api/metrics/heapdump?live=true")).build();
            var response = http.send(request, java.net.http.HttpResponse.BodyHandlers.ofFile(download));

            assertEquals(200, response.statusCode());
            String disposition = response.headers().firstValue("Content-Disposition").orElse("");
            assertTrue(disposition.matches("attachment; filename=\"heimdall-heap-\\d+-\\d{8}-\\d{6}\\.hprof\""), disposition);
            long length = Long.parseLong(response.headers().firstValue("Content-Length").orElseThrow());
            assertEquals(length, java.nio.file.Files.size(download));
            // .hprof files start with "JAVA PROFILE 1.0.x"
            byte[] head = new byte[12];
            try (var in = java.nio.file.Files.newInputStream(download)) {
                assertEquals(12, in.readNBytes(head, 0, 12));
            }
            assertTrue(new String(head).startsWith("JAVA PROFILE"));
        } finally {
            java.nio.file.Files.deleteIfExists(download);
        }

        // nothing is left on disk once the download is done (a dump holds every secret)
        java.util.Set<java.nio.file.Path> left = heapDumpDirs();
        left.removeAll(before);
        assertTrue(left.isEmpty(), "leftover dumps: " + left);
    }

    private static java.util.Set<java.nio.file.Path> heapDumpDirs() throws java.io.IOException {
        java.nio.file.Path tmp = java.nio.file.Path.of(System.getProperty("java.io.tmpdir"));
        try (var files = java.nio.file.Files.list(tmp)) {
            return files.filter(p -> p.getFileName().toString().startsWith("heimdall-heap-"))
                    .collect(java.util.stream.Collectors.toCollection(java.util.HashSet::new));
        }
    }

    @Test
    void healthEndpointCountsSnapshots() {
        metricsHistory.add(new MetricsSnapshot(metricsService.getMetrics()));

        given().get("/heimdall/api/health")
                .then()
                .statusCode(200)
                .body("status", equalTo("UP"))
                .body("snapshots", greaterThan(0));
    }

    @Test
    void snapshotHasTheJvmDetails() {
        given().get("/heimdall/api/metrics")
                .then()
                .statusCode(200)
                .body("memoryPools.metaspaceUsedMb", greaterThan(0f))
                .body("memoryPools.buffers.name", hasItem("direct"))
                .body("processInfo.classesLoaded", greaterThan(0))
                .body("topThreads", notNullValue())
                .body("gcActivity.collectionsLastMinute", greaterThanOrEqualTo(0));
    }

    @Test
    void gcEventsAfterACollection() throws InterruptedException {
        given().post("/heimdall/api/metrics/gc").then().statusCode(200);
        // the notification comes in on the JVM's own thread
        for (int i = 0; i < 50; i++) {
            int size = given().get("/heimdall/api/metrics/gc/events").then().statusCode(200)
                    .extract().path("size()");
            if (size > 0) break;
            Thread.sleep(100);
        }
        given().get("/heimdall/api/metrics/gc/events")
                .then()
                .body("size()", greaterThan(0))
                .body("[0].collector", notNullValue())
                .body("[0].durationMs", greaterThanOrEqualTo(0))
                .body("[0].freedMb", notNullValue());
    }

    @Test
    void perMinuteHistory() {
        given().queryParam("range", "1h").get("/heimdall/api/metrics/history")
                .then()
                .statusCode(200)
                .body("size()", greaterThanOrEqualTo(0));
    }
}
