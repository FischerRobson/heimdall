package com.fischer.heimdall.runtime;

import io.quarkus.test.junit.QuarkusTest;
import io.restassured.http.ContentType;
import org.jboss.logging.Logger;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class RuntimeApiTest {

    private static final Logger APP_LOG = Logger.getLogger("sample.app");

    @Test
    void applicationLogsAreCaptured() {
        APP_LOG.info("order 42 shipped");
        APP_LOG.error("payment failed", new IllegalStateException("card declined"));

        List<Map<String, Object>> entries = given().get("/heimdall/api/logs/recent")
                .then().statusCode(200).extract().path("findAll { it.logger == 'sample.app' }");
        assertTrue(entries.stream().anyMatch(e -> "order 42 shipped".equals(e.get("message")) && "INFO".equals(e.get("level"))));
        Map<String, Object> error = entries.stream().filter(e -> "payment failed".equals(e.get("message"))).findFirst().orElseThrow();
        assertEquals("ERROR", error.get("level"));
        assertTrue(String.valueOf(error.get("stackTrace")).contains("card declined"));
        assertNotNull(error.get("thread"));
    }

    @Test
    void heimdallsOwnLogsAreNotCaptured() {
        Logger.getLogger("com.fischer.heimdall.something").info("internal");
        given().get("/heimdall/api/logs/recent")
                .then().body("findAll { it.logger.startsWith('com.fischer.heimdall.') }.size()", is(0));
    }

    @Test
    void loggerLevelChangesAndResets() {
        given().get("/heimdall/api/logs/loggers")
                .then().statusCode(200)
                .body("canChange", is(true))
                .body("loggers[0].name", equalTo("ROOT"));

        given().contentType(ContentType.JSON).body(Map.of("level", "debug"))
                .put("/heimdall/api/logs/loggers/sample.levels")
                .then().statusCode(200)
                .body("level", equalTo("DEBUG"))
                .body("effectiveLevel", equalTo("DEBUG"))
                .body("changed", is(true));
        assertTrue(Logger.getLogger("sample.levels").isDebugEnabled());

        given().delete("/heimdall/api/logs/loggers/sample.levels")
                .then().statusCode(200)
                .body("level", nullValue())
                .body("changed", is(false));
    }

    @Test
    void unknownLevelIsRejected() {
        given().contentType(ContentType.JSON).body(Map.of("level", "LOUD"))
                .put("/heimdall/api/logs/loggers/sample.levels")
                .then().statusCode(400);
    }

    @Test
    void configMasksSecretsAndListsExtensions() {
        given().get("/heimdall/api/config")
                .then().statusCode(200)
                .body("properties.find { it.name == 'sample.db.password' }.value", equalTo("***"))
                .body("properties.find { it.name == 'sample.db.password' }.masked", is(true))
                .body("properties.find { it.name == 'sample.db.url' }.value",
                        equalTo("jdbc:postgresql://admin:***@db:5432/app?password=***"))
                .body("properties.find { it.name == 'sample.greeting' }.value", equalTo("hello"))
                .body("properties.find { it.name == 'sample.greeting' }.source", notNullValue())
                .body("extensions.artifact", hasItem(startsWith("io.quarkus:quarkus-scheduler:")))
                .body("extensions.find { it.artifact.startsWith('io.quarkus:quarkus-scheduler:') }.name", equalTo("Scheduler"));
    }

    @Test
    void scheduledJobsCanBePausedAndResumed() {
        given().get("/heimdall/api/scheduler/jobs")
                .then().statusCode(200)
                .body("canControl", is(true))
                .body("jobs.id", hasItem("sample-job"))
                // Heimdall's own jobs (metrics collection, log flush) are left out
                .body("jobs.findAll { it.method.startsWith('com.fischer.heimdall.') }.size()", is(0));

        given().post("/heimdall/api/scheduler/jobs/sample-job/pause").then().statusCode(200);
        given().get("/heimdall/api/scheduler/jobs").then().body("jobs.find { it.id == 'sample-job' }.paused", is(true));
        given().post("/heimdall/api/scheduler/jobs/sample-job/resume").then().statusCode(200);
        given().get("/heimdall/api/scheduler/jobs").then().body("jobs.find { it.id == 'sample-job' }.paused", is(false));
    }

    @Test
    void unknownJob() {
        given().post("/heimdall/api/scheduler/jobs/nope/pause").then().statusCode(404);
    }

    @Test
    void inlineCredentialsAreMasked() {
        assertEquals("http://u:***@h/x", ConfigResource.maskInline("http://u:secret@h/x"));
        assertEquals("a;pwd=***;b", ConfigResource.maskInline("a;pwd=hunter2;b"));
        assertEquals("plain", ConfigResource.maskInline("plain"));
        assertEquals("http://u:***@h/x", ConfigResource.maskInline("http://u:se/cret@h/x"));
        assertEquals("org.x.Login required username=\"a\" password=***;",
                ConfigResource.maskInline("org.x.Login required username=\"a\" password=\"p w\";"));
    }

    @Test
    void secretConfigNames() {
        for (String name : new String[]{"app.encryption-key", "SIGNING_KEY", "sentry.dsn", "db.pwd",
                "tls.key-store-pass", "ssh.passphrase", "gcp.private-key-id", "quarkus.oidc.credentials.secret"}) {
            assertTrue(ConfigResource.isSecretName(name), name);
        }
        for (String name : new String[]{"quarkus.http.port", "app.greeting", "quarkus.datasource.username"}) {
            assertFalse(ConfigResource.isSecretName(name), name);
        }
    }

    @Test
    void capturedLogsAreMasked() {
        given().get("/sample/logged-error").then().statusCode(200);
        given().get("/heimdall/api/logs/recent").then().statusCode(200)
                .body("findAll { it.logger == 'sample.errors' }.stackTrace", everyItem(containsString("password=***")))
                .body("stackTrace", everyItem(anyOf(nullValue(), not(containsString("hunter2")))));
    }
}
