package com.fischer.heimdall.exceptions;

import com.fischer.heimdall.beans.BeansResource;
import com.fischer.heimdall.connections.ConnectionsResource;
import com.fischer.heimdall.health.HealthResource;
import com.fischer.heimdall.metrics.MetricsResource;
import com.fischer.heimdall.threads.ThreadDumpResource;
import com.fischer.heimdall.tracing.TraceResource;
import io.quarkus.arc.Arc;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.core.Response;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Method;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.equalTo;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Every Heimdall resource maps the same four exceptions the same way. The mapper methods are
 * called directly (a failure cannot be provoked over HTTP on most resources), and one real
 * request checks the mapper is wired in.
 */
@QuarkusTest
class ResourceExceptionMappersTest {

    @ParameterizedTest
    @ValueSource(classes = {HealthResource.class, ConnectionsResource.class, TraceResource.class,
            BeansResource.class, ThreadDumpResource.class, MetricsResource.class})
    void resourceMapsExceptionsLikeTheSharedMappers(Class<?> resource) throws Exception {
        Object instance = Arc.container().instance(resource).get();

        Response badRequest = call(resource, instance, "mapIllegalArgument", IllegalArgumentException.class,
                new IllegalArgumentException("bad input"));
        assertEquals(400, badRequest.getStatus());
        assertEquals("bad input", ((ErrorResponse) badRequest.getEntity()).getMessage());

        Response notFound = call(resource, instance, "mapNotFound", NotFoundException.class, new NotFoundException());
        assertEquals(404, notFound.getStatus());

        Response npe = call(resource, instance, "mapNullPointer", NullPointerException.class,
                new NullPointerException("secret detail"));
        assertEquals(500, npe.getStatus());
        assertEquals("An unexpected error occurred", ((ErrorResponse) npe.getEntity()).getMessage());

        Response other = call(resource, instance, "mapException", Exception.class,
                new IllegalStateException("/etc/secret"));
        assertEquals(500, other.getStatus());
        assertEquals("An unexpected error occurred", ((ErrorResponse) other.getEntity()).getMessage());
    }

    @org.junit.jupiter.api.Test
    void unknownThreadDumpIsAJsonNotFound() {
        given().get("/heimdall/api/threads/dumps/does-not-exist")
                .then().statusCode(404)
                .body("error", equalTo("NotFoundException"));
    }

    private static Response call(Class<?> resource, Object instance, String name, Class<?> argType, Exception arg) throws Exception {
        Method m = resource.getDeclaredMethod(name, argType);
        return (Response) m.invoke(instance, arg);
    }
}
