package sample;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

@RegisterRestClient(configKey = "self")
@Path("/sample")
public interface SelfClient {
    @GET
    @Path("/traceparent")
    @Produces(MediaType.TEXT_PLAIN)
    String traceparent(@QueryParam("token") String token);
}
