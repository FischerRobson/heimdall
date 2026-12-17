package com.fischer.heimdall.standalone;

import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@QuarkusTestResource(JmxServer.class)
class StandaloneTest {

    @Test
    void theSourceIsTheRemoteJvm() {
        given().get("/heimdall/api/source").then().statusCode(200)
                .body("local", is(false))
                .body("connected", is(true))
                .body("name", startsWith("localhost:"))
                .body("pid", is((int) ProcessHandle.current().pid()));
    }

    @Test
    void metricsThreadsAndDiagnosticsWorkOverJmx() {
        given().get("/heimdall/api/metrics").then().statusCode(200)
                .body("memoryInfo.inUsage", greaterThan(0f))
                .body("threadInfo.threadCount", greaterThan(0))
                .body("jvmInfo.pid", is((int) ProcessHandle.current().pid()));
        given().post("/heimdall/api/threads/dump").then().statusCode(anyOf(is(200), is(201)))
                .body("threads.size()", greaterThan(0));
        given().get("/heimdall/api/diagnostics/vm").then().statusCode(200)
                .body("flags.size()", greaterThan(0));
    }

    @Test
    void whatNeedsTheAgentIsOff() {
        given().get("/heimdall/api/features").then().statusCode(200)
                .body("agent", is(false))
                .body("heap-dump", is(false))
                .body("jfr", is(false));
    }

    @Test
    void listsTheJvmsOnThisMachine() {
        given().get("/heimdall/api/standalone/jvms").then().statusCode(200);
    }

    @Test
    void onlyLocalPidsCanBeChosenThroughTheApi() {
        given().contentType("application/json").body("{\"pid\":\"evil.example.com:1099\"}")
                .post("/heimdall/api/standalone/jvms").then().statusCode(400);
        given().contentType("application/json").body("{\"pid\":\"" + ProcessHandle.current().pid() + "\"}")
                .post("/heimdall/api/standalone/jvms").then().statusCode(400);
    }

    @Test
    void aJvmRunningHeimdallPointsToItsOwnDashboard() {
        // the test JVM is "remote" here and runs Heimdall itself: its MBean is registered
        given().get("/heimdall/api/source").then().body("dashboardUrl", endsWith("/heimdall/"));
    }
}
