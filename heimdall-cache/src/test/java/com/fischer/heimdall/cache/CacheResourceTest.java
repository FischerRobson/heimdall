package com.fischer.heimdall.cache;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;
import sample.PriceService;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class CacheResourceTest {

    @Inject
    PriceService prices;

    @Test
    void listsCachesWithTheirSize() {
        prices.price("a");
        prices.price("bb");

        given().get("/heimdall/api/cache")
                .then()
                .statusCode(200)
                .body("canInvalidate", is(true))
                .body("caches.name", hasItem("prices"))
                .body("caches.find { it.name == 'prices' }.size", greaterThanOrEqualTo(2));
    }

    @Test
    void invalidatesOneCache() {
        prices.price("x");
        int before = prices.computations();
        prices.price("x");
        assertEquals(before, prices.computations(), "second call comes from the cache");

        given().delete("/heimdall/api/cache/prices").then().statusCode(204);
        prices.price("x");
        assertEquals(before + 1, prices.computations(), "computed again after invalidation");
    }

    @Test
    void invalidatesAll() {
        prices.price("y");
        given().delete("/heimdall/api/cache").then().statusCode(204);
        given().get("/heimdall/api/cache").then().body("caches.find { it.name == 'prices' }.size", is(0));
    }

    @Test
    void unknownCache() {
        given().delete("/heimdall/api/cache/nope").then().statusCode(404);
    }
}
