package com.example.demo.orders;

import com.fischer.heimdall.tracing.HeimdallMonitor;
import jakarta.inject.Inject;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.util.List;
import java.util.Map;

@Path("/orders")
@Produces(MediaType.APPLICATION_JSON)
@HeimdallMonitor
public class OrderResource {
    @Inject
    OrderService orderService;

    @Inject
    @RestClient
    ShippingClient shipping;

    @GET
    @Path("/{id}/shipping")
    public Map<String, Object> withShipping(@PathParam("id") long id) {
        return Map.of("order", orderService.get(id), "shipping", shipping.quote(id));
    }

    @GET
    public List<Order> list() {
        return orderService.list();
    }

    @GET
    @Path("/{id}")
    public Order get(@PathParam("id") long id) {
        return orderService.get(id);
    }

    @POST
    @Consumes(MediaType.APPLICATION_JSON)
    public Response create(CreateOrderRequest request) {
        try {
            return Response.status(Response.Status.CREATED).entity(orderService.create(request)).build();
        } catch (IllegalArgumentException e) {
            return Response.status(Response.Status.BAD_REQUEST).entity(Map.of("error", e.getMessage())).build();
        }
    }

    @GET
    @Path("/summary/{prefix}")
    public Map<String, Object> summary(@PathParam("prefix") String prefix) {
        return orderService.summary(prefix);
    }

    @GET
    @Path("/report")
    public List<Order> slowReport() {
        return orderService.slowReport();
    }

    @GET
    @Path("/fail")
    public void fail() {
        orderService.fail();
    }
}
