package com.fischer.heimdall.exceptions;

import jakarta.ws.rs.core.Response;
import lombok.extern.jbosslog.JBossLog;

@JBossLog
public final class ExceptionMappers {
    private static final String INTERNAL_ERROR_MESSAGE = "An unexpected error occurred";

    private ExceptionMappers() {}

    public static Response notFound() {
        return Response
                .status(Response.Status.NOT_FOUND)
                .entity(new ErrorResponse(Response.Status.NOT_FOUND,
                        "Resource not found",
                        "NotFoundException"))
                .build();
    }

    public static Response badRequest(IllegalArgumentException e) {
        return Response
                .status(Response.Status.BAD_REQUEST)
                .entity(new ErrorResponse(Response.Status.BAD_REQUEST, e.getMessage(), "Bad Request"))
                .build();
    }

    public static Response nullPointer(NullPointerException e) {
        log.error("Heimdall endpoint failed", e);
        return Response
                .status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(new ErrorResponse(Response.Status.INTERNAL_SERVER_ERROR,
                        INTERNAL_ERROR_MESSAGE,
                        "NullPointerException"))
                .build();
    }

    public static Response internalError(Exception e) {
        log.error("Heimdall endpoint failed", e);
        return Response
                .status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(new ErrorResponse(
                        Response.Status.INTERNAL_SERVER_ERROR,
                        INTERNAL_ERROR_MESSAGE,
                        "InternalServerError"
                ))
                .build();
    }
}
