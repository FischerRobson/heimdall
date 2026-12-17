package com.fischer.heimdall.diagnostics;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.management.HotSpotDiagnosticMXBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.RuntimeMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/** JVM diagnostics beyond the MXBeans: class histogram, VM flags, native memory, full thread dump. */
@ApplicationScoped
public class DiagnosticsService {

    static final int DEFAULT_TOP = 200;
    static final int MAX_TOP = 2000;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    // walking the heap is expensive: one at a time
    private final ReentrantLock histogramLock = new ReentrantLock();

    // null when constructed directly (unit tests): this JVM then
    @jakarta.inject.Inject
    com.fischer.heimdall.jvm.JvmSource source;

    private com.fischer.heimdall.jvm.JvmSource jvm() {
        return source != null ? source : com.fischer.heimdall.jvm.JvmSources.LOCAL;
    }

    private javax.management.MBeanServerConnection server() {
        try {
            return jvm().connection();
        } catch (IOException e) {
            throw new UnsupportedOperationException("the JVM can't be reached: " + e.getMessage(), e);
        }
    }

    private String run(String operation, String... args) {
        return DiagnosticCommands.run(server(), operation, args);
    }

    public boolean available() {
        try {
            return DiagnosticCommands.available(jvm().connection());
        } catch (IOException e) {
            return false;
        }
    }

    /**
     * @param live true: full GC first, reachable objects only; false: no GC, garbage counted too
     * @throws IllegalStateException when another histogram is being taken
     */
    public ClassHistogram classHistogram(boolean live, int top) {
        if (!histogramLock.tryLock()) throw new IllegalStateException("A class histogram is already being taken");
        try {
            long start = System.nanoTime();
            String output = live ? run("gcClassHistogram")
                    : run("gcClassHistogram", "-all");
            long tookMs = (System.nanoTime() - start) / 1_000_000;
            return ClassHistogram.parse(output, live, tookMs, Math.max(1, Math.min(top, MAX_TOP)));
        } finally {
            histogramLock.unlock();
        }
    }

    /** @param withArguments include the command line (secrets masked) */
    public VmInfo vmInfo(boolean withArguments) {
        RuntimeMXBean runtime = jvm().runtime();
        List<VmInfo.Flag> flags = available() ? VmInfo.parseFlags(run("vmFlags")) : List.of();
        List<String> collectors = jvm().garbageCollectors().stream()
                .map(GarbageCollectorMXBean::getName).toList();
        List<String> arguments = withArguments
                ? runtime.getInputArguments().stream().map(VmInfo::maskArgument).toList()
                : null;
        return new VmInfo(runtime.getVmName(), runtime.getVmVersion(), flags, collectors,
                jvm().os().getAvailableProcessors(), jvm().memory().getHeapMemoryUsage().getMax(), arguments);
    }

    public NativeMemory nativeMemory() {
        if (!available()) return NativeMemory.DISABLED;
        try {
            return NativeMemory.parse(run("vmNativeMemory", "summary", "scale=KB"));
        } catch (UnsupportedOperationException e) {
            return NativeMemory.DISABLED;
        }
    }

    public VirtualThreadsDump virtualThreads() throws IOException {
        Path file = dumpThreads();
        try {
            return VirtualThreadsDump.parse(Files.readString(file), MAPPER);
        } finally {
            deleteDump(file);
        }
    }

    /**
     * The full thread dump as JSON, in a private temporary file the caller streams and then
     * removes with {@link #deleteDump(Path)}.
     */
    public Path dumpThreads() throws IOException {
        // the dump goes to a file on the JVM's own machine
        if (!jvm().local()) throw new UnsupportedOperationException("Thread dumps to file need Heimdall inside the JVM");
        HotSpotDiagnosticMXBean bean = jvm().hotspot();
        if (bean == null) throw new UnsupportedOperationException("Thread dumps to file are not supported on this JVM");
        Path dir = Files.createTempDirectory("heimdall-threads-");   // owner-only on POSIX
        Path file = dir.resolve("threads.json");
        try {
            bean.dumpThreads(file.toString(), HotSpotDiagnosticMXBean.ThreadDumpFormat.JSON);
        } catch (IOException | RuntimeException e) {
            deleteDump(file);
            throw e;
        }
        return file;
    }

    public static void deleteDump(Path file) {
        try {
            Files.deleteIfExists(file);
            Path dir = file.getParent();
            if (dir != null && dir.getFileName().toString().startsWith("heimdall-threads-")) Files.deleteIfExists(dir);
        } catch (IOException ignored) {
            // best effort
        }
    }
}
