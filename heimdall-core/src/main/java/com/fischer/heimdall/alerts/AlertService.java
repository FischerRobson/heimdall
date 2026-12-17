package com.fischer.heimdall.alerts;

import com.fischer.heimdall.connections.ConnectionInfo;
import com.fischer.heimdall.connections.ConnectionsService;
import com.fischer.heimdall.endpoints.EndpointStatsRegistry;
import com.fischer.heimdall.endpoints.EndpointStatsView;
import com.fischer.heimdall.events.EventLog;
import com.fischer.heimdall.metrics.Metrics;
import com.fischer.heimdall.stats.LatencyHistogram;
import io.quarkus.runtime.configuration.DurationConverter;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.Config;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.logging.Logger;

import java.lang.management.ManagementFactory;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Checks the alert rules against every metrics collection. Rules are configured with
 * heimdall.alert.&lt;rule&gt;.threshold / .for / .enabled; all of them are on by default
 * with conservative thresholds, and heimdall.alert.enabled=false turns alerting off.
 */
@ApplicationScoped
public class AlertService {

    private static final Logger LOG = Logger.getLogger(AlertService.class);
    // pools and consumers are read through their MBeans or a TCP probe: not every collection
    static final long CONNECTIONS_EVERY_MS = 30_000;
    static final long ENDPOINT_WINDOW_MS = 60_000;
    static final long MIN_CALLS_FOR_P95 = 10;
    static final double MIN_CALLS_FOR_ERROR_RATE = 10;

    @Inject
    EndpointStatsRegistry endpoints;

    @Inject
    ConnectionsService connections;

    @Inject
    EventLog events;

    @Inject
    AlertNotifier notifier;

    // rules fed by optional modules (heimdall-health)
    @Inject
    jakarta.enterprise.inject.Instance<AlertSource> sources;

    private final AlertEngine engine = new AlertEngine();
    private final Map<AlertRule, RuleConfig> rules = new EnumMap<>(AlertRule.class);
    private final Deque<TimedCounts> endpointCounts = new ArrayDeque<>();
    private boolean enabled;
    private long connectionsCheckedAt;
    private Map<String, Double> poolUsage = Map.of();
    private Map<String, Double> kafkaLag = Map.of();

    public record RuleConfig(AlertRule rule, boolean enabled, double threshold, long forMs) {}

    private record TimedCounts(long at, Map<String, long[]> counts) {}

    @PostConstruct
    void configure() {
        configure(ConfigProvider.getConfig());
    }

    void configure(Config config) {
        enabled = config.getOptionalValue("heimdall.alert.enabled", Boolean.class).orElse(true);
        for (AlertRule rule : AlertRule.values()) {
            String prefix = "heimdall.alert." + rule.key() + ".";
            boolean on = config.getOptionalValue(prefix + "enabled", Boolean.class).orElse(true);
            double threshold = config.getOptionalValue(prefix + "threshold", Double.class).orElse(rule.defaultThreshold());
            String duration = config.getOptionalValue(prefix + "for", String.class).orElse(rule.defaultFor());
            rules.put(rule, new RuleConfig(rule, on, threshold, DurationConverter.parseDuration(duration).toMillis()));
        }
    }

    public boolean isEnabled() {
        return enabled;
    }

    public List<RuleConfig> rules() {
        return List.copyOf(rules.values());
    }

    public List<Alert> active() {
        return engine.active();
    }

    public List<Alert> history() {
        return engine.history();
    }

    public void clearHistory() {
        engine.clearHistory();
    }

    /** Called with each collection; never throws into it. */
    public void evaluate(Metrics metrics) {
        if (!enabled || metrics == null) return;
        try {
            evaluate(metrics, System.currentTimeMillis());
        } catch (RuntimeException e) {
            LOG.debug("alert evaluation failed", e);
        }
    }

    synchronized void evaluate(Metrics metrics, long now) {
        if (metrics.getMemoryInfo() != null) check(AlertRule.HEAP, global(metrics.getMemoryInfo().getPercentage()), now);
        if (metrics.getCpuInfo() != null) check(AlertRule.CPU, global(metrics.getCpuInfo().getProcessCpuLoad()), now);
        if (metrics.getThreadInfo() != null) check(AlertRule.BLOCKED_THREADS, global(metrics.getThreadInfo().getThreadBlocked()), now);
        if (on(AlertRule.DEADLOCK)) {
            long[] deadlocked = ManagementFactory.getThreadMXBean().findDeadlockedThreads();
            check(AlertRule.DEADLOCK, global(deadlocked == null ? 0 : deadlocked.length), now);
        }
        if (metrics.getGcActivity() != null) {
            check(AlertRule.GC_TIME, global(metrics.getGcActivity().totalDurationMsLastMinute() / 600.0), now);
        }
        if (on(AlertRule.ENDPOINT_ERRORS) || on(AlertRule.ENDPOINT_P95)) checkEndpoints(now);
        if ((on(AlertRule.POOL) || on(AlertRule.KAFKA_LAG)) && now - connectionsCheckedAt >= CONNECTIONS_EVERY_MS) {
            connectionsCheckedAt = now;
            readConnections();
        }
        check(AlertRule.POOL, poolUsage, now);
        check(AlertRule.KAFKA_LAG, kafkaLag, now);
        if (sources != null) {
            for (AlertSource source : sources) {
                Map<String, Double> readings;
                try {
                    readings = source.readings();
                } catch (RuntimeException e) {
                    LOG.debug("an alert source failed", e);
                    continue;
                }
                check(source.rule(), readings == null ? Map.of() : readings, now);
            }
        }
    }

    private void checkEndpoints(long now) {
        Map<String, Double> errorRates = new HashMap<>();
        for (EndpointStatsView e : endpoints.snapshot()) {
            // a single failed call out of two is not a 50% error rate worth waking someone for
            if (e.requestsPerSecond() * 60 >= MIN_CALLS_FOR_ERROR_RATE) {
                errorRates.put(e.httpMethod() + " " + e.route(), e.errorRatePct());
            }
        }
        check(AlertRule.ENDPOINT_ERRORS, errorRates, now);

        // p95 of the last minute, from the histogram counts a minute ago and now
        Map<String, long[]> current = endpoints.histograms();
        endpointCounts.addLast(new TimedCounts(now, current));
        while (endpointCounts.size() > 1 && now - endpointCounts.peekFirst().at() > ENDPOINT_WINDOW_MS) {
            endpointCounts.removeFirst();
        }
        Map<String, long[]> before = endpointCounts.peekFirst().counts();
        Map<String, Double> p95 = new HashMap<>();
        current.forEach((endpoint, counts) -> {
            double value = LatencyHistogram.percentileBetween(before == current ? null : before.get(endpoint),
                    counts, 0.95, MIN_CALLS_FOR_P95);
            if (value >= 0) p95.put(endpoint, value);
        });
        check(AlertRule.ENDPOINT_P95, p95, now);
    }

    private void readConnections() {
        Map<String, Double> pools = new HashMap<>();
        Map<String, Double> lag = new HashMap<>();
        try {
            for (ConnectionInfo c : connections.detectConnections()) {
                Map<String, Object> stats = c.getStats();
                if (stats == null) continue;
                if (stats.get("usagePercent") instanceof Number usage) pools.put(c.getName(), usage.doubleValue());
                if (stats.get("recordsLagMax") instanceof Number records) lag.put(c.getName(), records.doubleValue());
            }
        } catch (RuntimeException e) {
            LOG.debug("could not read connections for alerts", e);
            return;
        }
        poolUsage = pools;
        kafkaLag = lag;
    }

    private boolean on(AlertRule rule) {
        return rules.get(rule).enabled();
    }

    private void check(AlertRule rule, Map<String, Double> readings, long now) {
        RuleConfig config = rules.get(rule);
        if (!config.enabled()) return;
        for (Alert alert : engine.evaluate(rule, config.threshold(), config.forMs(), readings, now)) {
            boolean firing = "firing".equals(alert.status());
            if (firing) LOG.warnv("Heimdall alert: {0}", alert.message());
            else LOG.infov("Heimdall alert resolved: {0}", alert.message());
            events.record("alert", (firing ? "alert: " : "resolved: ") + alert.message());
            notifier.notify(alert);
        }
    }

    private static Map<String, Double> global(double value) {
        return Map.of("", value);
    }
}
