package com.fischer.heimdall.tracing;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class RedactorTest {

    @ParameterizedTest
    @ValueSource(strings = {"password", "userPassword", "access_token", "refreshToken", "client-secret",
            "X-Api-Key", "apiKey", "Proxy-Authorization", "JSESSIONID", "x-csrf-token", "credentials"})
    void sensitiveNamesAreRecognizedByFragment(String name) {
        assertTrue(Redactor.isSensitiveName(name), name);
    }

    @ParameterizedTest
    @ValueSource(strings = {"user", "name", "orderId", "content-type", "theme"})
    void ordinaryNamesAreKept(String name) {
        assertFalse(Redactor.isSensitiveName(name), name);
    }

    @Test
    void jsonValuesOfAnyTypeAreMasked() {
        String body = "{\"user\":\"ana\",\"password\":\"hunter2\",\"pin_token\":1234,"
                + "\"access_token\":\"a\\\"b\",\"apiKey\":null,\"nested\":{\"clientSecret\":\"s\"}}";

        String redacted = Redactor.body(body, "application/json");

        assertEquals("{\"user\":\"ana\",\"password\":\"***\",\"pin_token\":\"***\","
                + "\"access_token\":\"***\",\"apiKey\":\"***\",\"nested\":{\"clientSecret\":\"***\"}}", redacted);
    }

    @Test
    void formFieldsAreMasked() {
        String redacted = Redactor.body("user=ana&password=hunter2&remember=on&api%5Fkey=k",
                "application/x-www-form-urlencoded;charset=UTF-8");

        assertEquals("user=ana&password=***&remember=on&api%5Fkey=***", redacted);
    }

    @Test
    void xmlElementsAreMasked() {
        String redacted = Redactor.body("<login><user>ana</user><ns:password a=\"1\">hunter2</ns:password></login>",
                "application/xml");

        assertEquals("<login><user>ana</user><ns:password a=\"1\">***</ns:password></login>", redacted);
    }

    @Test
    void credentialsKeepOnlyTheScheme() {
        assertEquals("Bearer ***", Redactor.credentials("Bearer eyJhbGciOiJIUzI1NiJ9.payload.signature"));
        assertEquals("Basic ***", Redactor.credentials("Basic YWxhZGRpbjpvcGVuc2VzYW1l"));
        assertEquals("***", Redactor.credentials("rawtoken"));
    }

    @Test
    void cookieHeadersKeepNamesAndAttributesOnly() {
        assertEquals("sid=***; theme=***", Redactor.header("Cookie", "sid=abc123; theme=dark"));
        assertEquals("session=***; Path=/; HttpOnly", Redactor.header("Set-Cookie", "session=abc123; Path=/; HttpOnly"));
    }

    @Test
    void otherHeadersAreMaskedByName() {
        assertEquals("***", Redactor.header("X-Api-Key", "k-123"));
        assertEquals("application/json", Redactor.header("Content-Type", "application/json"));
    }
}
