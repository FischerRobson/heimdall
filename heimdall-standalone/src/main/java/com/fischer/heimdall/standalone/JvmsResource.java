package com.fischer.heimdall.standalone;

import com.sun.tools.attach.VirtualMachine;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.Map;

/** The JVMs on this machine Heimdall could attach to: for picking a target. */
@Path("/heimdall/api/standalone/jvms")
@Produces(MediaType.APPLICATION_JSON)
public class JvmsResource {

    @GET
    public List<Map<String, String>> jvms() {
        String self = String.valueOf(ProcessHandle.current().pid());
        return VirtualMachine.list().stream()
                .filter(vm -> !vm.id().equals(self))
                .map(vm -> Map.of("pid", vm.id(), "name", vm.displayName().split(" ")[0]))
                .toList();
    }
}
