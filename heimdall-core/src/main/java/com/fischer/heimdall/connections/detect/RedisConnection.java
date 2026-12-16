package com.fischer.heimdall.connections.detect;

import com.fischer.heimdall.connections.ConnectionInfo;
import com.fischer.heimdall.connections.ConnectionStatus;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import com.fischer.heimdall.tracing.HeimdallMonitor;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.*;

@ApplicationScoped
@HeimdallMonitor
public class RedisConnection {

    @Inject
    BeanManager beanManager;

    private static final int DEFAULT_PORT = 6379;

    // e.g. redis://[user:password@]host:6379/0 — several hosts are comma-separated.
    // The port lives in this URI: there is no quarkus.redis.port property.
    @ConfigProperty(name = "quarkus.redis.hosts")
    Optional<String> redisHosts;

    public void detect(List<ConnectionInfo> connectionInfoList) {

        // strategy 1 — JMX MBeans (Lettuce client registers these)
        List<ConnectionInfo> fromJmx = detectViaJmx();
        if (!fromJmx.isEmpty()) {
            connectionInfoList.addAll(fromJmx);
            return;
        }

        // strategy 2 — a Redis client bean, or at least the config: ping the server.
        // A bean alone used to be reported as UP without ever talking to Redis.
        if (detectViaCdi() || redisHosts.isPresent()) {
            connectionInfoList.add(buildFromConfig());
        }

        // if none of the above — Redis is not configured, return nothing
    }

    /**
     * host:port of the first configured host — never the raw setting, which can hold
     * a password (redis://user:password@host).
     */
    private String displayHost() {
        URI uri = firstHost(redisHosts.orElse(null));
        return uri == null ? null : uri.getHost() + ":" + (uri.getPort() > 0 ? uri.getPort() : DEFAULT_PORT);
    }

    /** First configured host, or null when there is none or it can't be parsed. */
    static URI firstHost(String hosts) {
        if (hosts == null || hosts.isBlank()) return null;
        String first = hosts.split(",")[0].trim();
        if (!first.contains("://")) first = "redis://" + first;
        try {
            URI uri = new URI(first);
            return uri.getHost() == null ? null : uri;
        } catch (URISyntaxException e) {
            return null;
        }
    }

    private List<ConnectionInfo> detectViaJmx() {
        List<ConnectionInfo> result = new ArrayList<>();
        MBeanServer mBeanServer = ManagementFactory.getPlatformMBeanServer();

        try {
            // Lettuce connection pool MBeans
            Set<ObjectName> lettucePoolBeans = mBeanServer.queryNames(
                    new ObjectName("io.lettuce:*"), null
            );

            // Redisson MBeans
            Set<ObjectName> redissonBeans = mBeanServer.queryNames(
                    new ObjectName("org.redisson:*"), null
            );

            Set<ObjectName> allBeans = new HashSet<>();
            allBeans.addAll(lettucePoolBeans);
            allBeans.addAll(redissonBeans);

            if (allBeans.isEmpty()) return result;

            UniqueNames names = new UniqueNames();
            for (ObjectName bean : allBeans) {
                Map<String, Object> stats = new LinkedHashMap<>();

                double usedConnections  = getDouble(mBeanServer, bean, "UsedConnections");
                double freeConnections  = getDouble(mBeanServer, bean, "FreeConnections");
                double maxConnections   = getDouble(mBeanServer, bean, "MaxConnections");
                double activeCount      = getDouble(mBeanServer, bean, "ActiveCount");
                double idleCount        = getDouble(mBeanServer, bean, "IdleCount");

                if (usedConnections >= 0)  stats.put("usedConnections",  (int) usedConnections);
                if (freeConnections >= 0)  stats.put("freeConnections",  (int) freeConnections);
                if (maxConnections >= 0)   stats.put("maxConnections",   (int) maxConnections);
                if (activeCount >= 0)      stats.put("activeCount",      (int) activeCount);
                if (idleCount >= 0)        stats.put("idleCount",        (int) idleCount);

                // a client registers several MBeans; only those with pool numbers are a card
                if (stats.isEmpty()) continue;

                String host = displayHost();
                if (host != null) stats.put("host", host);

                result.add(ConnectionInfo.builder()
                        .name(names.of(bean.getKeyProperty("name") != null
                                ? bean.getKeyProperty("name")
                                : "Redis"))
                        .type("cache")
                        .technology(bean.getDomain().contains("redisson") ? "Redisson" : "Lettuce")
                        .status(ConnectionStatus.UP)
                        .host(host != null ? host : "unknown")
                        .stats(stats)
                        .checkedAt(Instant.now())
                        .build());
            }

        } catch (Exception ignored) {}

        return result;
    }

    private boolean detectViaCdi() {
        try {
            // check for Quarkus Redis datasource bean
            var redisTypes = List.of(
                    "io.quarkus.redis.datasource.ReactiveRedisDataSource",
                    "io.quarkus.redis.datasource.RedisDataSource",
                    "io.vertx.redis.client.Redis"
            );

            for (String typeName : redisTypes) {
                try {
                    Class<?> clazz = Class.forName(typeName);
                    if (!beanManager.getBeans(clazz).isEmpty()) {
                        return true;
                    }
                } catch (ClassNotFoundException ignored) {}
            }

        } catch (Exception ignored) {}

        return false;
    }

    private ConnectionInfo buildFromConfig() {
        URI uri = firstHost(redisHosts.orElse(null));
        Map<String, Object> stats = new LinkedHashMap<>();
        ConnectionStatus status;

        if (uri == null) {
            // a client bean without a usable host (e.g. a unix socket) — can't check it
            status = ConnectionStatus.UNKNOWN;
        } else {
            int port = uri.getPort() > 0 ? uri.getPort() : DEFAULT_PORT;
            stats.put("host", uri.getHost());
            stats.put("port", port);
            // over TLS a plain-text PING can't work; reaching the port has to do
            boolean up = "rediss".equalsIgnoreCase(uri.getScheme())
                    ? Reachability.tcp(uri.getHost(), port)
                    : Reachability.redisPing(uri.getHost(), port);
            status = up ? ConnectionStatus.UP : ConnectionStatus.DOWN;
        }

        return ConnectionInfo.builder()
                .name("Redis")
                .type("cache")
                .technology("Redis")
                .status(status)
                .host(uri != null ? uri.getHost() + ":" + stats.get("port") : "unknown")
                .stats(stats)
                .checkedAt(Instant.now())
                .build();
    }

    private double getDouble(MBeanServer server, ObjectName name, String attribute) {
        try {
            Object val = server.getAttribute(name, attribute);
            if (val instanceof Number) return ((Number) val).doubleValue();
            return -1;
        } catch (Exception e) {
            return -1;
        }
    }
}