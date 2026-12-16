package com.fischer.heimdall.endpoints;

import com.fischer.heimdall.stats.LatencyHistogram;
import com.fischer.heimdall.stats.RateWindow;

import java.util.concurrent.atomic.AtomicLong;

/** Live counters of one endpoint (HTTP method + route template). Lock-free. */
public class EndpointStats {

    private final AtomicLong calls = new AtomicLong();
    private final AtomicLong clientErrors = new AtomicLong();
    private final AtomicLong serverErrors = new AtomicLong();
    private final AtomicLong totalNanos = new AtomicLong();
    private final AtomicLong maxNanos = new AtomicLong();
    private final LatencyHistogram histogram = new LatencyHistogram();
    private final RateWindow window = new RateWindow();
    private volatile long lastCalledAt;

    public void record(long durationNanos, int status) {
        boolean serverError = status >= 500;
        calls.incrementAndGet();
        if (serverError) serverErrors.incrementAndGet();
        else if (status >= 400) clientErrors.incrementAndGet();
        totalNanos.addAndGet(durationNanos);
        maxNanos.accumulateAndGet(durationNanos, Math::max);
        histogram.record(durationNanos);
        window.record(serverError);
        lastCalledAt = System.currentTimeMillis();
    }

    long[] histogramCounts() {
        return histogram.counts();
    }

    public EndpointStatsView snapshot(String httpMethod, String route) {
        long n = calls.get();
        LatencyHistogram.Percentiles p = histogram.percentiles();
        RateWindow.Rate recent = window.rate();
        return new EndpointStatsView(
                httpMethod,
                route,
                n,
                clientErrors.get(),
                serverErrors.get(),
                n == 0 ? 0 : round(totalNanos.get() / 1_000_000.0 / n),
                p.p50Ms(),
                p.p95Ms(),
                p.p99Ms(),
                round(maxNanos.get() / 1_000_000.0),
                recent.perSecond(),
                recent.errorRatePct(),
                lastCalledAt);
    }

    private static double round(double ms) {
        return Math.round(ms * 100) / 100.0;
    }
}
