package com.fischer.heimdall.metrics;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.lang.management.ThreadMXBean;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.jupiter.api.Assertions.*;

class ThreadCpuSamplerTest {

    private final ThreadMXBean mx = ManagementFactory.getThreadMXBean();

    private List<ThreadCpu> sample(ThreadCpuSampler sampler) {
        long[] ids = mx.getAllThreadIds();
        ThreadInfo[] infos = mx.getThreadInfo(ids, 0);
        return sampler.top(ids, infos);
    }

    @Test
    void findsTheThreadThatBurnsCpu() throws InterruptedException {
        ThreadCpuSampler sampler = new ThreadCpuSampler();
        AtomicBoolean stop = new AtomicBoolean();
        Thread burner = new Thread(() -> {
            long x = 0;
            while (!stop.get()) x += System.nanoTime() % 7;
            if (x == 42) System.out.println();
        }, "cpu-burner");
        burner.start();
        try {
            assertTrue(sample(sampler).isEmpty(), "the first sample has nothing to compare with");
            Thread.sleep(300);
            List<ThreadCpu> top = sample(sampler);

            assertTrue(top.size() <= ThreadCpuSampler.TOP);
            // among the top, not necessarily first: the JIT's compiler threads can be just
            // as busy in a short window (seen on GraalVM)
            ThreadCpu burnerCpu = top.stream().filter(t -> "cpu-burner".equals(t.name())).findFirst()
                    .orElseThrow(() -> new AssertionError("cpu-burner not in " + top));
            assertTrue(burnerCpu.cpuPercent() > 30, "burner at " + burnerCpu.cpuPercent() + "%");
            assertTrue(burnerCpu.cpuPercent() <= 100);
            for (int i = 1; i < top.size(); i++) {
                assertTrue(top.get(i - 1).cpuPercent() >= top.get(i).cpuPercent(), "busiest first: " + top);
            }
        } finally {
            stop.set(true);
            burner.join();
        }
    }

    @Test
    void allocationRateNeedsTwoSamples() {
        ThreadCpuSampler sampler = new ThreadCpuSampler();
        assertNull(sampler.allocationRateMbPerSec());
        byte[][] garbage = new byte[64][];
        for (int i = 0; i < garbage.length; i++) garbage[i] = new byte[1024 * 1024];
        Double rate = sampler.allocationRateMbPerSec();
        assertNotNull(rate);
        assertTrue(rate > 0, "allocated 64 MB, rate " + rate);
        assertEquals(64, garbage.length);
    }
}
