package com.fischer.heimdall.standalone;

import com.fischer.heimdall.exceptions.ExceptionMappers;
import com.sun.tools.attach.VirtualMachine;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import lombok.RequiredArgsConstructor;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@Path("/heimdall/api/standalone/jvms")
@Produces(MediaType.APPLICATION_JSON)
@RequiredArgsConstructor
public class JvmsResource {
    private final RemoteJvmSource source;

    public record Choice(String pid) {}

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response choose(Choice choice) {
        try {
            source.select(choice == null ? null : choice.pid());
            return Response.ok(Map.of("name", source.name())).build();
        } catch (IllegalArgumentException e) {
            return Response.status(400).entity(Map.of("message", e.getMessage())).build();
        } catch (IOException e) {
            return Response.status(502).entity(Map.of("message", "can't attach: " + e.getMessage())).build();
        }
    }

    @GET
    public Response jvms() {
        String self = String.valueOf(ProcessHandle.current().pid());
        return Response.ok(VirtualMachine.list().stream()
                .filter(vm -> !vm.id().equals(self))
                .map(vm -> Map.of("pid", vm.id(), "name", vm.displayName().isBlank() ? "(no name)" : vm.displayName().split(" ")[0],
                        "current", String.valueOf(vm.id().equals(source.target()))))
                .toList()).build();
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
