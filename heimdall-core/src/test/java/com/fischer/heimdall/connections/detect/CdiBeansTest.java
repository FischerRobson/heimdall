package com.fischer.heimdall.connections.detect;

import io.quarkus.test.junit.QuarkusTest;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/** How Redis and RabbitMQ clients are found in the CDI container, without those libraries on the classpath. */
@QuarkusTest
class CdiBeansTest {

    @Inject
    BeanManager beanManager;

    @ApplicationScoped
    public static class FakeRedisClient {}

    public static class NotABean {}

    @Test
    void findsAClientThatIsABean() {
        assertTrue(CdiBeans.anyPresent(beanManager, List.of(FakeRedisClient.class.getName())));
    }

    @Test
    void ignoresAClassThatIsNotABean() {
        assertFalse(CdiBeans.anyPresent(beanManager, List.of(NotABean.class.getName())));
    }

    @Test
    void ignoresALibraryThatIsNotOnTheClasspath() {
        assertFalse(CdiBeans.anyPresent(beanManager, List.of("com.rabbitmq.client.NoSuchThing")));
    }

    @Test
    void oneMissingTypeDoesNotHideAnother() {
        assertTrue(CdiBeans.anyPresent(beanManager, List.of("com.nope.Missing", FakeRedisClient.class.getName())));
    }

    @Test
    void knownClientTypesStayListed() {
        assertTrue(RedisConnection.CLIENT_TYPES.contains("io.vertx.redis.client.Redis"));
        assertTrue(RabbitMQConnection.CLIENT_TYPES.contains("com.rabbitmq.client.Connection"));
    }
}
