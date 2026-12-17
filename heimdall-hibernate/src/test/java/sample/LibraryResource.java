package sample;

import jakarta.inject.Inject;
import jakarta.persistence.EntityManager;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;

import java.util.List;

@Path("/library")
@Produces(MediaType.APPLICATION_JSON)
public class LibraryResource {
    @Inject
    EntityManager em;

    @GET
    @Path("/n-plus-one")
    @Transactional
    public List<String> nPlusOne() {
        return em.createQuery("from Book order by id", Book.class).getResultList().stream()
                .map(b -> b.title + " by " + em.createQuery("select a.name from Book x join x.author a where x.id = :id", String.class)
                        .setParameter("id", b.id).getSingleResult())
                .toList();
    }

    @GET
    @Path("/joined")
    @Transactional
    public List<String> joined() {
        return em.createQuery("from Book b join fetch b.author order by b.id", Book.class).getResultList().stream()
                .map(b -> b.title + " by " + b.author.name)
                .toList();
    }

    @GET
    @Path("/by-title")
    @Transactional
    public long byTitle() {
        return em.createNativeQuery("select count(*) from Book where title = 'Secret Title 42'").getSingleResult() instanceof Number n
                ? n.longValue() : -1;
    }
}
