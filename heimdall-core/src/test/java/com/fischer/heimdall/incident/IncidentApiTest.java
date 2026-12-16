package com.fischer.heimdall.incident;

import io.quarkus.test.junit.QuarkusTest;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class IncidentApiTest {

    @Test
    void theBundleHasEveryPartAndNoSecrets() throws Exception {
        given().get("/sample/boom").then().statusCode(500);

        byte[] zip = given().get("/heimdall/api/incident").then().statusCode(200)
                .header("Content-Disposition", containsString("heimdall-incident-"))
                .extract().asByteArray();

        Map<String, String> files = new HashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                files.put(entry.getName(), new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        }
        for (String part : new String[]{"summary.json", "metrics-3m.json", "metrics-1h.json", "threads.json",
                "traces.json", "endpoints.json", "methods.json", "errors.json", "alerts.json", "events.json",
                "vm.json", "logs.json", "config.json"}) {
            assertTrue(files.containsKey(part), part + " missing: " + files.keySet());
        }
        assertTrue(files.get("errors.json").contains("IllegalStateException"));
        assertTrue(files.get("summary.json").contains("\"heimdallVersion\""));
        assertTrue(files.get("config.json").contains("sample.db.password"));
        files.forEach((name, content) -> assertFalse(content.contains("hunter2"), "a secret leaked into " + name + ": "
                + content.substring(Math.max(0, content.indexOf("hunter2") - 300), Math.min(content.length(), content.indexOf("hunter2") + 50))));
    }
}
