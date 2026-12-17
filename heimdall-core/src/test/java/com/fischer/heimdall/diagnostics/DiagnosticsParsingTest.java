package com.fischer.heimdall.diagnostics;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DiagnosticsParsingTest {
    @Test
    void classHistogramKeepsTheBiggestClasses() {
        String output = """
                 num     #instances         #bytes  class name (module)
                -------------------------------------------------------
                   1:        121558        7713344  [B (java.base@21)
                   2:         89605        2150520  java.lang.String (java.base@21)
                   3:            10       90000000  com.example.Cache$Entry
                Total        211173       99863864
                """;
        ClassHistogram h = ClassHistogram.parse(output, true, 12, 2);
        assertEquals(3, h.getClasses());
        assertEquals(211173, h.getTotalInstances());
        assertEquals(99863864, h.getTotalBytes());
        assertEquals(2, h.getTop().size());
        assertEquals("com.example.Cache$Entry", h.getTop().get(0).getClassName());
        assertNull(h.getTop().get(0).getModule());
        assertEquals("[B", h.getTop().get(1).getClassName());
        assertEquals("java.base@21", h.getTop().get(1).getModule());
        assertTrue(h.isLive());
    }

    @Test
    void nativeMemorySummary() {
        String output = """

                Native Memory Tracking:

                (Omitting categories weighting less than 1KB)

                Total: reserved=5524736KB, committed=357244KB
                       malloc: 1234KB #5678
                -                 Java Heap (reserved=3977216KB, committed=251904KB)
                                            (mmap: reserved=3977216KB, committed=251904KB)
                -                     Class (reserved=1048920KB, committed=1880KB)
                -                      Code (reserved=248172KB, committed=10292KB)
                """;
        NativeMemory nmt = NativeMemory.parse(output);
        assertTrue(nmt.isEnabled());
        assertEquals(357244L * 1024, nmt.getCommittedBytes());
        assertEquals(3, nmt.getCategories().size());
        assertEquals("Java Heap", nmt.getCategories().get(0).getName());
        assertEquals("Code", nmt.getCategories().get(1).getName(), "by committed size");
        assertFalse(NativeMemory.parse("Native memory tracking is not enabled").isEnabled());
    }

    @Test
    void vmFlags() {
        List<VmInfo.Flag> flags = VmInfo.parseFlags(
                "-XX:CICompilerCount=4 -XX:+UseG1GC -XX:-UseCompressedClassPointers -XX:MaxHeapSize=4294967296");
        assertEquals(List.of(
                new VmInfo.Flag("CICompilerCount", "4"),
                new VmInfo.Flag("MaxHeapSize", "4294967296"),
                new VmInfo.Flag("UseCompressedClassPointers", "false"),
                new VmInfo.Flag("UseG1GC", "true")), flags);
    }

    @Test
    void commandLineSecretsAreMasked() {
        assertEquals("-Dheimdall.auth.token=***", VmInfo.maskArgument("-Dheimdall.auth.token=abc"));
        assertEquals("-Ddb.url=jdbc:postgresql://u:***@h/db", VmInfo.maskArgument("-Ddb.url=jdbc:postgresql://u:pw@h/db"));
        assertEquals("-Xmx512m", VmInfo.maskArgument("-Xmx512m"));
        assertEquals("-Dquarkus.http.port=8080", VmInfo.maskArgument("-Dquarkus.http.port=8080"));
    }

    @Test
    void threadDumpGroupsIdenticalStacks() throws Exception {
        String json = """
                {"threadDump": {"time": "2026-12-16T10:00:00Z", "threadContainers": [
                  {"container": "<root>", "threads": [
                    {"tid": "1", "name": "main", "stack": ["a.Main.main(Main.java:1)"]}]},
                  {"container": "java.util.concurrent.ThreadPoolExecutor@9", "threads": [
                    {"tid": "20", "name": "executor-thread-1", "stack": ["a.Pool.work(Pool.java:3)"]}]},
                  {"container": "java.util.concurrent.ThreadPerTaskExecutor@1", "threads": [
                    {"tid": "30", "name": "", "stack": ["java.base/java.lang.VirtualThread.park(VirtualThread.java:582)", "a.Job.run(Job.java:9)", "java.base/java.lang.VirtualThread.run(VirtualThread.java:309)"]},
                    {"tid": "31", "name": "", "stack": ["java.base/java.lang.VirtualThread.park(VirtualThread.java:582)", "a.Job.run(Job.java:9)", "java.base/java.lang.VirtualThread.run(VirtualThread.java:309)"]},
                    {"tid": "32", "name": "worker", "virtual": true, "stack": ["a.Other.run(Other.java:2)"]}]}
                ]}}""";
        VirtualThreadsDump dump = VirtualThreadsDump.parse(json, new ObjectMapper());
        assertEquals(5, dump.getTotalThreads());
        assertEquals(3, dump.getVirtualThreads(), "a pool's platform thread is not virtual");
        assertEquals("java.util.concurrent.ThreadPerTaskExecutor@1", dump.getContainers().get(0).getName());
        assertEquals(3, dump.getContainers().get(0).getThreads());
        VirtualThreadsDump.StackGroup top = dump.getStacks().get(0);
        assertEquals(2, top.getCount());
        assertTrue(top.isVirtual());
        assertEquals(List.of("#30", "#31"), top.getSampleNames());
    }
}
