package com.fischer.heimdall.exceptions;

import jakarta.ws.rs.core.Response;
import org.jboss.logging.Logger;

public final class ExceptionMappers {

    private static final Logger LOG = Logger.getLogger(ExceptionMappers.class);

    // what a client sees for any unexpected failure — the exception message can carry
    // internals (paths, class names, SQL, hosts), so it goes to the log, not the response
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
        LOG.error("Heimdall endpoint failed", e);
        return Response
                .status(Response.Status.INTERNAL_SERVER_ERROR)
                .entity(new ErrorResponse(Response.Status.INTERNAL_SERVER_ERROR,
                        INTERNAL_ERROR_MESSAGE,
                        "NullPointerException"))
                .build();
    }

    public static Response internalError(Exception e) {
        LOG.error("Heimdall endpoint failed", e);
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
