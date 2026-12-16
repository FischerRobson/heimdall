package com.fischer.heimdall.profiling;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class ProfilingApiTest {

    @AfterEach
    void stop() {
        given().post("/heimdall/api/profiling/sampling/stop");
        given().delete("/heimdall/api/profiling/sampling");
    }

    @Test
    void featureIsReported() {
        given().get("/heimdall/api/features").then().body("jfr", is(true));
    }

    @Test
    void samplingBuildsACallTree() throws InterruptedException {
        given().post("/heimdall/api/profiling/sampling/start")
                .then().statusCode(200).body("sampling", is(true));

        Thread burner = new Thread(ProfilingApiTest::burn, "cpu-burner");
        burner.start();
        try {
            Poll.until(20_000, () ->
                    given().get("/heimdall/api/profiling/flamegraph").then().extract().jsonPath().getLong("value") > 20);
        } finally {
            burner.interrupt();
        }

        Map<String, Object> tree = given().get("/heimdall/api/profiling/flamegraph")
                .then().statusCode(200).body("name", equalTo("all")).extract().as(Map.class);
        assertTrue(contains(tree, "com.fischer.heimdall.profiling.ProfilingApiTest.burn"),
                "the burning method shows up in the tree");
    }

    @Test
    void recordingCanBeDownloaded() {
        given().post("/heimdall/api/profiling/recording/start?seconds=30")
                .then().statusCode(200).body("state", equalTo("RUNNING"));
        given().post("/heimdall/api/profiling/recording/start")
                .then().statusCode(409);

        byte[] jfr = given().get("/heimdall/api/profiling/recording/download")
                .then().statusCode(200)
                .header("Content-Disposition", containsString(".jfr"))
                .extract().asByteArray();
        assertTrue(jfr.length > 1000);
        assertEquals("FLR", new String(jfr, 0, 3), "JFR file magic");

        // downloaded = discarded
        given().get("/heimdall/api/profiling/recording/download").then().statusCode(404);
        given().get("/heimdall/api/profiling/status").then().body("recording.state", equalTo("NONE"));
    }

    @Test
    void pinnedIsAList() {
        given().get("/heimdall/api/profiling/pinned").then().statusCode(200).body("$", instanceOf(List.class));
    }

    private static void burn() {
        double x = 0;
        while (!Thread.currentThread().isInterrupted()) {
            for (int i = 0; i < 1_000_000; i++) x += Math.sqrt(i) * Math.sin(x);
        }
        if (x == 42) System.out.println(x);
    }

    @SuppressWarnings("unchecked")
    private static boolean contains(Map<String, Object> node, String name) {
        if (name.equals(node.get("name"))) return true;
        for (Map<String, Object> child : (List<Map<String, Object>>) node.get("children")) {
            if (contains(child, name)) return true;
        }
        return false;
    }
}
