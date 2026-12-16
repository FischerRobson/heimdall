package com.example.demo.orders;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import org.eclipse.microprofile.rest.client.inject.RegisterRestClient;

import java.util.Map;

/**
 * A "shipping service" the demo calls over HTTP; it is the demo itself
 * (quarkus.rest-client.shipping.url), so one request shows both sides sharing a trace id.
 */
@RegisterRestClient(configKey = "shipping")
@Path("/shipping")
public interface ShippingClient {

    @GET
    @Path("/quote/{id}")
    @Produces(MediaType.APPLICATION_JSON)
    Map<String, Object> quote(@PathParam("id") long id);
}
