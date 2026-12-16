package com.fischer.heimdall.events;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class EventsApiTest {

    @Inject
    EventLog events;

    @Test
    void changingALogLevelLeavesAMarker() {
        given().contentType(ContentType.JSON).body("{\"level\":\"DEBUG\"}")
                .put("/heimdall/api/logs/loggers/sample.events").then().statusCode(200);
        given().delete("/heimdall/api/logs/loggers/sample.events").then().statusCode(200);

        given().get("/heimdall/api/events").then().statusCode(200)
                .body("findAll { it.type == 'log-level' }.message",
                        hasItems("logger sample.events set to DEBUG", "logger sample.events reset to inherited"));
    }

    @Test
    void sinceKeepsOnlyNewerEvents() {
        events.record("test", "before");
        long cut = System.currentTimeMillis() + 1;
        given().queryParam("since", cut).get("/heimdall/api/events").then().statusCode(200)
                .body("message", not(hasItem("before")));
    }
}
