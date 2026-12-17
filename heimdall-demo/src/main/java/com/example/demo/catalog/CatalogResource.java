package com.example.demo.catalog;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;
import java.util.Map;

/**
 * A small catalog in H2, for the heimdall-hibernate module: its SQL shows in traces and
 * on the Database page, and /catalog/slow is an N+1 on purpose (the errors page warns).
 */
@Path("/catalog")
@Produces(MediaType.APPLICATION_JSON)
public class CatalogResource {

    @Inject
    EntityManager em;

    /** One query with a join. */
    @GET
    @Transactional
    public List<Map<String, Object>> products() {
        return em.createQuery("from Product p join fetch p.category order by p.id", Product.class).getResultList()
                .stream().map(CatalogResource::view).toList();
    }

    /** N+1 on purpose: one more query per product for its category name. */
    @GET
    @Path("/slow")
    @Transactional
    public List<Map<String, Object>> slow() {
        return em.createQuery("from Product order by id", Product.class).getResultList().stream()
                .map(p -> Map.<String, Object>of("name", p.name, "category",
                        em.createQuery("select c.name from Product x join x.category c where x.id = :id", String.class)
                                .setParameter("id", p.id).getSingleResult()))
                .toList();
    }

    private static Map<String, Object> view(Product p) {
        return Map.of("id", p.id, "name", p.name, "price", p.price, "category", p.category.name);
    }
}
