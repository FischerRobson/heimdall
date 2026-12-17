package com.fischer.heimdall.hibernate;

import com.fischer.heimdall.config.HeimdallSettings;
import com.fischer.heimdall.stats.RateWindow;
import com.fischer.heimdall.tracing.HeimdallSpan;
import com.fischer.heimdall.tracing.HeimdallTrace;
import com.fischer.heimdall.tracing.TraceContext;
import jakarta.annotation.PostConstruct;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Every SQL statement Hibernate runs: a span in the request's trace (when there is one)
 * and per-statement numbers. Hibernate hands the SQL to the statement inspector when it
 * prepares the statement; the timing listener then reports when it starts and ends
 * executing, on the same thread, so the pending statement is kept per thread.
 */
@ApplicationScoped
public class SqlRecorder {

    static final int MAX_STATEMENTS = 500;
    private static final int MAX_SPAN_SQL = 500;

    // Hibernate creates the timing listener itself, outside CDI
    private static volatile SqlRecorder instance;

    @Inject
    HeimdallSettings settings;

    @Inject
    TraceContext traceContext;

    private final ThreadLocal<Pending> pending = new ThreadLocal<>();
    private final Map<String, Counter> statements = new ConcurrentHashMap<>();
    private final RateWindow rate = new RateWindow();
    private volatile boolean timingSeen;

    private static final class Pending {
        final String sql;
        final HeimdallSpan span;
        long startNanos;

        Pending(String sql, HeimdallSpan span) {
            this.sql = sql;
            this.span = span;
        }
    }

    private static final class Counter {
        final AtomicLong count = new AtomicLong();
        final AtomicLong timed = new AtomicLong();
        final AtomicLong totalNanos = new AtomicLong();
        final AtomicLong maxNanos = new AtomicLong();
    }

    @PostConstruct
    void register() {
        instance = this;
    }

    static SqlRecorder instance() {
        return instance;
    }

    /** From the statement inspector: Hibernate is about to prepare this SQL. */
    void statement(String sql) {
        if (settings == null || !settings.isEnabled()) return;
        String normalized = SqlNormalizer.normalize(sql);
        rate.record(false);
        counter(normalized).count.incrementAndGet();

        HeimdallSpan span = null;
        HeimdallTrace trace = traceContext.current();
        if (trace != null) {
            HeimdallSpan parent = traceContext.currentSpan();
            span = HeimdallSpan.builder()
                    .id(UUID.randomUUID().toString())
                    .parentId(parent == null ? null : parent.getId())
                    .className("SQL")
                    .methodName(normalized.length() > MAX_SPAN_SQL ? normalized.substring(0, MAX_SPAN_SQL) + "…" : normalized)
                    .layer("sql")
                    .startTime(System.currentTimeMillis())
                    .build();
            span.getTags().put("statement", SqlNormalizer.verb(normalized));
            trace.addSpan(span);
        }
        pending.set(new Pending(normalized, span));
    }

    /** From the timing listener. */
    void executionStarted() {
        Pending p = pending.get();
        if (p != null) p.startNanos = System.nanoTime();
    }

    /** From the timing listener. */
    void executionEnded() {
        Pending p = pending.get();
        if (p == null || p.startNanos == 0) return;
        long nanos = System.nanoTime() - p.startNanos;
        p.startNanos = 0;
        timingSeen = true;
        Counter c = counter(p.sql);
        c.timed.incrementAndGet();
        c.totalNanos.addAndGet(nanos);
        c.maxNanos.accumulateAndGet(nanos, Math::max);
        if (p.span != null) {
            p.span.setDuration(nanos / 1_000_000);
            p.span.getTags().put("timeUs", String.valueOf(nanos / 1_000));
        }
    }

    private Counter counter(String sql) {
        Counter c = statements.get(sql);
        if (c != null) return c;
        // bounded: a statement built with literals by string concatenation would otherwise
        // grow this forever (normalizing catches most, not all)
        if (statements.size() >= MAX_STATEMENTS) return new Counter();
        return statements.computeIfAbsent(sql, k -> new Counter());
    }

    public boolean timingSeen() {
        return timingSeen;
    }

    public RateWindow.Rate rate() {
        return rate.rate();
    }

    /** @param by count, max, avg or total */
    public List<SqlStats> top(String by, int limit) {
        Comparator<SqlStats> order = switch (by) {
            case "max" -> Comparator.comparingDouble(SqlStats::maxMs);
            case "avg" -> Comparator.comparingDouble(SqlStats::avgMs);
            case "total" -> Comparator.comparingDouble(SqlStats::totalMs);
            default -> Comparator.comparingLong(SqlStats::count);
        };
        return statements.entrySet().stream()
                .map(e -> view(e.getKey(), e.getValue()))
                .sorted(order.reversed())
                .limit(limit)
                .toList();
    }

    public void reset() {
        statements.clear();
    }

    private static SqlStats view(String sql, Counter c) {
        long timed = c.timed.get();
        double total = c.totalNanos.get() / 1e6;
        return new SqlStats(sql, c.count.get(), timed, timed == 0 ? 0 : round(total / timed),
                round(c.maxNanos.get() / 1e6), round(total));
    }

    private static double round(double ms) {
        return Math.round(ms * 100) / 100.0;
    }
}
