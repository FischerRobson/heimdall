package com.fischer.heimdall.standalone;

import com.sun.tools.attach.VirtualMachine;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.Map;

/** The JVMs on this machine Heimdall could attach to: for picking a target. */
@Path("/heimdall/api/standalone/jvms")
@Produces(MediaType.APPLICATION_JSON)
public class JvmsResource {

    @Inject
    RemoteJvmSource source;

    public record Choice(String pid) {}

    /** Watch another JVM on this machine (an action: admin only). */
    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response choose(Choice choice) {
        try {
            source.select(choice == null ? null : choice.pid());
            return Response.ok(Map.of("name", source.name())).build();
        } catch (IllegalArgumentException e) {
            return Response.status(400).entity(Map.of("message", e.getMessage())).build();
        } catch (java.io.IOException e) {
            return Response.status(502).entity(Map.of("message", "can't attach: " + e.getMessage())).build();
        }
    }

    @GET
    public List<Map<String, String>> jvms() {
        String self = String.valueOf(ProcessHandle.current().pid());
        return VirtualMachine.list().stream()
                .filter(vm -> !vm.id().equals(self))
                .map(vm -> Map.of("pid", vm.id(), "name", vm.displayName().isBlank() ? "(no name)" : vm.displayName().split(" ")[0],
                        "current", String.valueOf(vm.id().equals(source.target()))))
                .toList();
    }
}
