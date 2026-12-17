package com.fischer.heimdall.appchecks;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import sample.ToggleCheck;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class HealthModuleTest {

    @Inject
    HealthMonitor monitor;

    @AfterEach
    void up() {
        ToggleCheck.up = true;
        monitor.refresh();
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    @Test
    void listsTheChecksWithTheirKindAndMaskedData() {
        given().get("/heimdall/api/checks?refresh=true").then().statusCode(200)
                .body("status", is("UP"))
                .body("checks.find { it.name == 'alive' }.kinds", contains("liveness"))
                .body("checks.find { it.name == 'toggle' }.kinds", contains("readiness"))
                .body("checks.find { it.name == 'toggle' }.data.password", is("****"))
                .body("checks.find { it.name == 'toggle' }.data.retries", is(3))
                .body("checks.find { it.name == 'toggle' }.data.url", not(containsString("hunter2")));
    }

    @Test
    void aDownCheckIsAChangeAnEventAndAnAlert() {
        given().get("/heimdall/api/checks?refresh=true").then().statusCode(200);
        ToggleCheck.up = false;
        given().get("/heimdall/api/checks?refresh=true").then().statusCode(200)
                .body("status", is("DOWN"))
                .body("checks.find { it.name == 'toggle' }.status", is("DOWN"))
                .body("history[0].check", is("toggle"))
                .body("history[0].from", is("UP"))
                .body("history[0].to", is("DOWN"));
        given().get("/heimdall/api/events").then()
                .body("message", hasItem(containsString("health: toggle UP → DOWN")));

        // the alert is evaluated with each collection
        Map<String, Double> readings = monitor.readings();
        org.junit.jupiter.api.Assertions.assertEquals(1.0, readings.get("toggle"));
        org.junit.jupiter.api.Assertions.assertEquals(0.0, readings.get("alive"));
        boolean fired = false;
        for (int i = 0; i < 60 && !fired; i++) {
            fired = given().get("/heimdall/api/alerts").then().extract()
                    .jsonPath().getList("active.findAll { it.rule == 'health-down' }.subject").contains("toggle");
            if (!fired) sleep(250);
        }
        org.junit.jupiter.api.Assertions.assertTrue(fired, "the health-down alert fired");

        ToggleCheck.up = true;
        given().get("/heimdall/api/checks?refresh=true").then()
                .body("history[0].to", is("UP"));
    }
}
