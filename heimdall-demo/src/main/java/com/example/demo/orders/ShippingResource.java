package com.example.demo.orders;

import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/** The other side of ShippingClient. */
@Path("/shipping")
@Produces(MediaType.APPLICATION_JSON)
public class ShippingResource {

    @GET
    @Path("/quote/{id}")
    public Map<String, Object> quote(@PathParam("id") long id) throws InterruptedException {
        Thread.sleep(ThreadLocalRandom.current().nextInt(10, 60));
        return Map.of("orderId", id, "price", 9.9, "days", 2);
    }
}
