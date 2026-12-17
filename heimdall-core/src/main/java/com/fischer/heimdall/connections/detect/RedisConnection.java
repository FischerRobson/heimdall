package com.fischer.heimdall.connections.detect;

import com.fischer.heimdall.connections.ConnectionInfo;
import com.fischer.heimdall.connections.ConnectionStatus;
import com.fischer.heimdall.tracing.HeimdallMonitor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.spi.BeanManager;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.lang.management.ManagementFactory;
import java.net.URI;
import java.net.URISyntaxException;
import java.time.Instant;
import java.util.*;
import javax.management.MBeanServer;
import javax.management.ObjectName;

@ApplicationScoped
@HeimdallMonitor
@RequiredArgsConstructor
public class RedisConnection {
    private final BeanManager beanManager;

    private static final int DEFAULT_PORT = 6379;

    @ConfigProperty(name = "quarkus.redis.hosts")
    Optional<String> redisHosts;

    public void detect(List<ConnectionInfo> connectionInfoList) {
        List<ConnectionInfo> fromJmx = detectViaJmx();
        if (!fromJmx.isEmpty()) {
            connectionInfoList.addAll(fromJmx);
            return;
        }

        if (detectViaCdi() || redisHosts.isPresent()) {
            connectionInfoList.add(buildFromConfig());
        }
    }

    private String displayHost() {
        URI uri = firstHost(redisHosts.orElse(null));
        return uri == null ? null : uri.getHost() + ":" + (uri.getPort() > 0 ? uri.getPort() : DEFAULT_PORT);
    }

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
            Set<ObjectName> lettucePoolBeans = mBeanServer.queryNames(
                    new ObjectName("io.lettuce:*"), null
            );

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

    static final List<String> CLIENT_TYPES = List.of(
            "io.quarkus.redis.datasource.ReactiveRedisDataSource",
            "io.quarkus.redis.datasource.RedisDataSource",
            "io.vertx.redis.client.Redis");

    private boolean detectViaCdi() {
        return CdiBeans.anyPresent(beanManager, CLIENT_TYPES);
    }

    private ConnectionInfo buildFromConfig() {
        URI uri = firstHost(redisHosts.orElse(null));
        Map<String, Object> stats = new LinkedHashMap<>();
        ConnectionStatus status;

        if (uri == null) {
            status = ConnectionStatus.UNKNOWN;
        } else {
            int port = uri.getPort() > 0 ? uri.getPort() : DEFAULT_PORT;
            stats.put("host", uri.getHost());
            stats.put("port", port);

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