package com.fischer.heimdall.diagnostics;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fischer.heimdall.download.FileDownload;
import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.jvm.JvmSources;
import com.sun.management.HotSpotDiagnosticMXBean;
import io.vertx.ext.web.RoutingContext;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.StreamingOutput;

import java.io.IOException;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.RuntimeMXBean;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;
import javax.management.MBeanServerConnection;

@ApplicationScoped
public class DiagnosticsService {
    static final int DEFAULT_TOP = 200;
    static final int MAX_TOP = 2000;

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final ReentrantLock histogramLock = new ReentrantLock();

    @Inject
    JvmSource source;

    private JvmSource jvm() {
        return source != null ? source : JvmSources.LOCAL;
    }

    private MBeanServerConnection server() {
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

    public Path dumpThreads() throws IOException {
        if (!jvm().local()) throw new UnsupportedOperationException("Thread dumps to file need Heimdall inside the JVM");
        HotSpotDiagnosticMXBean bean = jvm().hotspot();
        if (bean == null) throw new UnsupportedOperationException("Thread dumps to file are not supported on this JVM");
        Path dir = Files.createTempDirectory("heimdall-threads-");
        Path file = dir.resolve("threads.json");
        try {
            bean.dumpThreads(file.toString(), HotSpotDiagnosticMXBean.ThreadDumpFormat.JSON);
        } catch (IOException | RuntimeException e) {
            deleteDump(file);
            throw e;
        }
        return file;
    }

    public FileDownload threadsDownload(RoutingContext request) throws IOException {
        Path file = dumpThreads();
        file.toFile().deleteOnExit();
        file.getParent().toFile().deleteOnExit();
        if (request != null) request.addEndHandler(ignored -> deleteDump(file));
        long size = Files.size(file);
        StreamingOutput body = out -> {
            try {
                Files.copy(file, out);
            } finally {
                deleteDump(file);
            }
        };
        String filename = "heimdall-threads-" + ProcessHandle.current().pid() + "-"
                + DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss").format(LocalDateTime.now()) + ".json";
        return new FileDownload(filename, size, body);
    }

    public static void deleteDump(Path file) {
        try {
            Files.deleteIfExists(file);
            Path dir = file.getParent();
            if (dir != null && dir.getFileName().toString().startsWith("heimdall-threads-")) Files.deleteIfExists(dir);
        } catch (IOException ignored) {
        }
    }
}
