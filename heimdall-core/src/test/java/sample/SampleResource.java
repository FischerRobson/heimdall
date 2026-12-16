package sample;

import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.FormParam;
import jakarta.ws.rs.core.NewCookie;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.Map;
import com.fischer.heimdall.tracing.HeimdallMonitor;

/**
 * Stand-in for a host-application endpoint. Its path has no /heimdall/api prefix —
 * the tests use it to check that Heimdall no longer moves the host app's routes.
 */
@Path("/sample")
@HeimdallMonitor
public class SampleResource {

    @Inject
    SampleService sampleService;

    @GET
    @Path("/hello")
    @Produces(MediaType.TEXT_PLAIN)
    public String hello(@QueryParam("name") String name) {
        return sampleService.greet(name, "secret");
    }

    /** Path parameter with a regex: stats group calls under /sample/items/{id}. */
    @GET
    @Path("/items/{id: \\d+}")
    @Produces(MediaType.TEXT_PLAIN)
    public String item(@jakarta.ws.rs.PathParam("id") long id) {
        return sampleService.find(id);
    }

    /** Unhandled exception: Quarkus turns it into a 500 outside JAX-RS. */
    @GET
    @Path("/boom")
    public void boom() {
        sampleService.fail();
    }

    @org.eclipse.microprofile.rest.client.inject.RestClient
    SelfClient self;

    /** Calls another "service" with the REST Client: an outgoing call span. */
    @GET
    @Path("/outgoing")
    @Produces(MediaType.TEXT_PLAIN)
    public String outgoing() {
        return self.traceparent("secret-token");
    }

    /** What the called service sees: the traceparent it got. */
    @GET
    @Path("/traceparent")
    @Produces(MediaType.TEXT_PLAIN)
    public String traceparent(@jakarta.ws.rs.HeaderParam("traceparent") String traceparent) {
        return traceparent == null ? "none" : traceparent;
    }

    /** Fails, catches and logs the failure at ERROR: the error page still sees it. */
    @GET
    @Path("/logged-error")
    @Produces(MediaType.TEXT_PLAIN)
    public String loggedError() {
        try {
            throw new IllegalArgumentException("bad input, password=hunter2");
        } catch (IllegalArgumentException e) {
            org.jboss.logging.Logger.getLogger("sample.errors").error("could not process", e);
            return "handled";
        }
    }

    /** A 500 answered without an exception. */
    @GET
    @Path("/unavailable")
    public Response unavailable() {
        return Response.serverError().build();
    }

    /** Echoes a JSON body back — exercises request/response body capture and redaction. */
    @POST
    @Path("/login")
    @Consumes(MediaType.APPLICATION_JSON)
    @Produces(MediaType.APPLICATION_JSON)
    public Map<String, Object> login(Map<String, Object> body) {
        sampleService.tagged(String.valueOf(body.get("user")));
        return Map.of("user", String.valueOf(body.get("user")), "token", "abc.def.ghi");
    }

    /** Classic HTML login form — its body is form-encoded, not JSON. */
    @POST
    @Path("/form-login")
    @Consumes(MediaType.APPLICATION_FORM_URLENCODED)
    @Produces(MediaType.TEXT_PLAIN)
    public String formLogin(@FormParam("user") String user, @FormParam("password") String password) {
        return "welcome " + user;
    }

    /** Sets a session cookie — the Set-Cookie response header must not leak it. */
    @GET
    @Path("/cookie")
    @Produces(MediaType.TEXT_PLAIN)
    public Response cookie() {
        return Response.ok("ok")
                .cookie(new NewCookie.Builder("session").value("s3cr3t-session").path("/").build())
                .build();
    }
}
