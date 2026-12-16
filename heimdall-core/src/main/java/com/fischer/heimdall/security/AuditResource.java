package com.fischer.heimdall.security;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import lombok.RequiredArgsConstructor;

import java.util.List;

/** Admin only (see HeimdallGuard). */
@Path("/heimdall/api/audit")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class AuditResource {

    private final AuditLog audit;

    @GET
    public List<AuditEntry> recent() {
        return audit.recent();
    }
}
