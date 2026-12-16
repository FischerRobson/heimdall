package com.fischer.heimdall.stats;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.*;

class LatencyHistogramTest {

    @Test
    void emptyHistogramReportsZeros() {
        assertEquals(new LatencyHistogram.Percentiles(0, 0, 0, 0), new LatencyHistogram().percentiles());
    }

    @Test
    void bucketsAreMonotonicAndCoverAMinute() {
        assertEquals(0, LatencyHistogram.bucketOf(0));
        assertEquals(0, LatencyHistogram.bucketOf(100_000));
        int previous = 0;
        for (long nanos = 1; nanos < 120_000_000_000L; nanos *= 2) {
            int bucket = LatencyHistogram.bucketOf(nanos);
            assertTrue(bucket >= previous);
            assertTrue(nanos <= LatencyHistogram.upperBoundNanos(bucket) || bucket == LatencyHistogram.BOUNDED_BUCKETS);
            previous = bucket;
        }
        assertTrue(LatencyHistogram.upperBoundNanos(LatencyHistogram.BOUNDED_BUCKETS - 1) > 60e9);
    }

    @Test
    void percentilesStayWithinBucketResolution() {
        LatencyHistogram histogram = new LatencyHistogram();
        // uniform 1..1000 ms, in random order
        List<Integer> values = new ArrayList<>(IntStream.rangeClosed(1, 1000).boxed().toList());
        Collections.shuffle(values, new Random(42));
        values.forEach(ms -> histogram.record(ms * 1_000_000L));

        LatencyHistogram.Percentiles p = histogram.percentiles();
        assertEquals(1000, p.count());
        assertWithin(500, p.p50Ms());
        assertWithin(950, p.p95Ms());
        assertWithin(990, p.p99Ms());
    }

    @Test
    void percentilesNeverExceedTheLargestValue() {
        LatencyHistogram histogram = new LatencyHistogram();
        histogram.record(7_000_000);
        LatencyHistogram.Percentiles p = histogram.percentiles();
        assertEquals(7.0, p.p50Ms());
        assertEquals(7.0, p.p99Ms());
    }

    @Test
    void valuesBeyondTheLastBucketAreCounted() {
        LatencyHistogram histogram = new LatencyHistogram();
        histogram.record(120_000_000_000L);   // 2 minutes
        assertEquals(120_000.0, histogram.percentiles().p99Ms());
    }

    @Test
    void concurrentRecordsAreAllCounted() {
        LatencyHistogram histogram = new LatencyHistogram();
        IntStream.range(0, 10_000).parallel().forEach(i -> histogram.record(1_000_000L + i));
        assertEquals(10_000, histogram.percentiles().count());
    }

    // the reported value is the bucket's upper bound: never below the true value, at
    // most 15% above (one bucket)
    private static void assertWithin(double expected, double actual) {
        assertTrue(actual >= expected * 0.99 && actual <= expected * 1.16,
                "expected ~" + expected + " but was " + actual);
    }
}
