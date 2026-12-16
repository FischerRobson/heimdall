package com.fischer.heimdall.history;

import com.fischer.heimdall.metrics.CpuInfo;
import com.fischer.heimdall.metrics.GarbageCollector;
import com.fischer.heimdall.metrics.GarbageCollectorInfo;
import com.fischer.heimdall.metrics.MemoryInfo;
import com.fischer.heimdall.metrics.Metrics;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MinuteAggregatorTest {

    private static final Instant T0 = Instant.parse("2026-12-16T10:00:00Z");

    private static MetricsSnapshot snapshot(int secondsAfterT0, double heapMb, double cpu, long gcTimeMs) {
        Metrics m = new Metrics();
        MemoryInfo memory = new MemoryInfo();
        memory.setInUsage(heapMb);
        m.setMemoryInfo(memory);
        CpuInfo cpuInfo = new CpuInfo();
        cpuInfo.setSystemCpuLoad(cpu);
        m.setCpuInfo(cpuInfo);
        GarbageCollector gc = new GarbageCollector();
        gc.setName("G1");
        gc.setCollectionTime(gcTimeMs);
        GarbageCollectorInfo gcInfo = new GarbageCollectorInfo();
        gcInfo.addGarbageCollector(gc);
        m.setGarbageCollectorInfo(gcInfo);
        return new MetricsSnapshot(m, T0.plusSeconds(secondsAfterT0));
    }

    @Test
    void foldsEachMinuteIntoAverageAndMax() {
        MinuteAggregator aggregator = new MinuteAggregator(60);
        aggregator.add(snapshot(0, 100, 10, 0));
        aggregator.add(snapshot(20, 200, 30, 5));
        aggregator.add(snapshot(40, 300, 20, 5));
        aggregator.add(snapshot(61, 50, 5, 12));

        List<AggregatedSnapshot> minutes = aggregator.getAll();
        assertEquals(2, minutes.size());

        AggregatedSnapshot first = minutes.get(0);
        assertEquals(T0, first.timestamp());
        assertEquals(3, first.samples());
        assertEquals(new AggregatedSnapshot.Stat(200, 300), first.series().get("memory"));
        assertEquals(new AggregatedSnapshot.Stat(20, 30), first.series().get("cpu"));
        // GC time spent within the minute, from the cumulative counter
        assertEquals(5, first.series().get("gc").avg());

        AggregatedSnapshot second = minutes.get(1);
        assertEquals(T0.plusSeconds(60), second.timestamp());
        assertEquals(1, second.samples());
        assertEquals(7, second.series().get("gc").max());
    }

    @Test
    void keepsTheLastMinutesUpToTheLimit() {
        MinuteAggregator aggregator = new MinuteAggregator(3);
        for (int minute = 0; minute < 10; minute++) {
            aggregator.add(snapshot(minute * 60, minute, 0, 0));
        }
        List<AggregatedSnapshot> minutes = aggregator.getAll();
        assertEquals(3, minutes.size());
        assertEquals(T0.plusSeconds(9 * 60), minutes.get(2).timestamp());
        assertEquals(9, minutes.get(2).series().get("memory").avg());
    }

    @Test
    void missingSectionsAreLeftOut() {
        MinuteAggregator aggregator = new MinuteAggregator(5);
        aggregator.add(new MetricsSnapshot(new Metrics(), T0));
        AggregatedSnapshot minute = aggregator.getAll().get(0);
        assertEquals(1, minute.samples());
        assertTrue(minute.series().isEmpty());
    }

    @Test
    void historyServesBothRanges() {
        MetricsHistory history = new MetricsHistory();
        history.limit = 5;
        history.longLimit = 2;
        for (int minute = 0; minute < 4; minute++) {
            history.add(snapshot(minute * 60, 10, 0, 0));
        }
        assertEquals(4, history.getAll().size());
        assertEquals(2, history.getPerMinute().size());
    }
}
