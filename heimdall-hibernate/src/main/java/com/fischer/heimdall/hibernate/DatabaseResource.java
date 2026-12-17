package com.fischer.heimdall.hibernate;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;


@Path("/heimdall/api/database")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class DatabaseResource {
    private final DatabaseService database;

    @GET
    public Response database(@QueryParam("top") @DefaultValue("20") int top) {
        return Response.ok(database.snapshot(top)).build();
    }

    @DELETE
    public void reset() {
        database.reset();
    }

    @ServerExceptionMapper
    public Response mapIllegalArgument(IllegalArgumentException e) {
        return ExceptionMappers.badRequest(e);
    }

    @ServerExceptionMapper
    public Response mapNotFound(NotFoundException e) {
        return ExceptionMappers.notFound();
    }

    @ServerExceptionMapper
    public Response mapNullPointer(NullPointerException e) {
        return ExceptionMappers.nullPointer(e);
    }

    @ServerExceptionMapper
    public Response mapException(Exception e) {
        return ExceptionMappers.internalError(e);
    }
}
