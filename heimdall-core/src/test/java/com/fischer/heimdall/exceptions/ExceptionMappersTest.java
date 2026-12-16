package com.fischer.heimdall.exceptions;

import jakarta.ws.rs.core.Response;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ExceptionMappersTest {

    @Test
    void mapsToStatusAndErrorBody() {
        assertStatus(404, ExceptionMappers.notFound());
        assertStatus(400, ExceptionMappers.badRequest(new IllegalArgumentException("bad id")));
        assertStatus(500, ExceptionMappers.nullPointer(new NullPointerException("x is null")));
        assertStatus(500, ExceptionMappers.internalError(new IllegalStateException("broken")));
    }

    @Test
    void badRequestCarriesTheClientFacingMessage() {
        ErrorResponse body = (ErrorResponse) ExceptionMappers.badRequest(new IllegalArgumentException("bad id")).getEntity();
        assertEquals("bad id", body.getMessage());
    }

    @Test
    void unexpectedErrorsNeverExposeTheExceptionMessage() {
        // messages can carry internals (paths, SQL, hosts) — they go to the log only
        ErrorResponse body = (ErrorResponse) ExceptionMappers.internalError(
                new IllegalStateException("cannot open /etc/app/secret.key")).getEntity();
        assertEquals("An unexpected error occurred", body.getMessage());
        assertEquals("InternalServerError", body.getError());

        ErrorResponse npe = (ErrorResponse) ExceptionMappers.nullPointer(new NullPointerException("x is null")).getEntity();
        assertEquals("An unexpected error occurred", npe.getMessage());
    }

    private static void assertStatus(int expected, Response response) {
        assertEquals(expected, response.getStatus());
        assertInstanceOf(ErrorResponse.class, response.getEntity());
    }
}
