package com.fischer.heimdall.errors;

import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.List;

@Path("/heimdall/api/errors")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class ErrorsResource {

    private final ErrorRegistry errors;

    @GET
    public List<ErrorGroup> list() {
        return errors.list();
    }

    @DELETE
    public void clear() {
        errors.clear();
    }
}
