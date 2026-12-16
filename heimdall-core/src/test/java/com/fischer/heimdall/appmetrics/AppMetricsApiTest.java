package com.fischer.heimdall.appmetrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Timer;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
class AppMetricsApiTest {

    @Inject
    MeterRegistry registry;

    private static final AtomicInteger QUEUE = new AtomicInteger(7);

    @BeforeEach
    void meters() {
        Counter.builder("sample.orders").tag("status", "paid").register(registry).increment(3);
        Counter.builder("sample.orders").tag("status", "failed").register(registry).increment();
        Timer timer = Timer.builder("sample.latency").tag("op", "checkout").register(registry);
        timer.record(Duration.ofMillis(100));
        timer.record(Duration.ofMillis(300));
        registry.gauge("sample.queue", QUEUE);
    }

    @Test
    void listsMetersWithTypeAndTags() {
        given().get("/heimdall/api/app-metrics")
                .then().statusCode(200)
                .body("available", is(true))
                .body("meters.findAll { it.name == 'sample.orders' }.size()", is(2))
                .body("meters.find { it.name == 'sample.orders' && it.tags.status == 'paid' }.type", equalTo("counter"))
                .body("meters.find { it.name == 'sample.latency' }.type", equalTo("timer"))
                .body("meters.find { it.name == 'sample.latency' }.unit", equalTo("ms"))
                .body("meters.find { it.name == 'sample.queue' }.type", equalTo("gauge"));
    }

    @Test
    void readsACounterByItsTags() {
        given().queryParam("name", "sample.orders").queryParam("tag", "status:paid")
                .get("/heimdall/api/app-metrics/value")
                .then().statusCode(200)
                .body("size()", is(1))
                .body("[0].values.count", greaterThanOrEqualTo(3f));
    }

    @Test
    void timesAreInMilliseconds() {
        given().queryParam("name", "sample.latency").queryParam("tag", "op:checkout")
                .get("/heimdall/api/app-metrics/value")
                .then().statusCode(200)
                .body("[0].values.count", greaterThanOrEqualTo(2f))
                .body("[0].values.maxMs", greaterThanOrEqualTo(300f))
                .body("[0].values.totalMs", greaterThanOrEqualTo(400f));
    }

    @Test
    void readsAGauge() {
        given().queryParam("name", "sample.queue")
                .get("/heimdall/api/app-metrics/value")
                .then().statusCode(200)
                .body("[0].values.value", equalTo(7f));
    }

    @Test
    void withoutTagsEveryMatchComesBack() {
        given().queryParam("name", "sample.orders")
                .get("/heimdall/api/app-metrics/value")
                .then().statusCode(200).body("size()", is(2));
    }

    @Test
    void unknownMeterOrBadTag() {
        given().queryParam("name", "nope").get("/heimdall/api/app-metrics/value").then().statusCode(404);
        given().queryParam("name", "sample.orders").queryParam("tag", "status")
                .get("/heimdall/api/app-metrics/value").then().statusCode(400);
    }
}
