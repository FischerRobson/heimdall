package com.example.it;

import jakarta.inject.Inject;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;

import java.util.Map;

@Path("/items")
@Produces(MediaType.APPLICATION_JSON)
public class ItemResource {
    @Inject
    PriceHandler prices;

    @Inject
    StockService stock;

    @GET
    @Path("/{id: \\d+}")
    public Map<String, Object> item(@PathParam("id") long id) {
        return Map.of("id", id, "price", prices.price(id), "stock", stock.stock(id));
    }

    @GET
    @Path("/search")
    public Map<String, Object> search(@QueryParam("q") String[] terms) {
        return Map.of("terms", terms == null ? 0 : terms.length);
    }
}
