package com.fischer.heimdall.metrics;

import com.fischer.heimdall.jvm.JvmSource;
import com.sun.management.HotSpotDiagnosticMXBean;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.locks.ReentrantLock;

@ApplicationScoped
public class HeapDumpService {
    @Inject
    JvmSource source;

    private final ReentrantLock lock = new ReentrantLock();

    public Path dump(boolean live) throws IOException {
        if (!lock.tryLock()) {
            throw new IllegalStateException("A heap dump is already in progress");
        }
        try {
            if (source != null && !source.local()) {
                throw new UnsupportedOperationException("Heap dumps need Heimdall inside the JVM");
            }
            HotSpotDiagnosticMXBean bean;
            try {
                bean = ManagementFactory.getPlatformMXBean(HotSpotDiagnosticMXBean.class);
            } catch (Exception | LinkageError e) {
                bean = null;
            }
            if (bean == null) {
                throw new UnsupportedOperationException("Heap dumps are not supported on this JVM");
            }

            Path dir = Files.createTempDirectory("heimdall-heap-");
            Path file = dir.resolve("heap.hprof");
            try {
                bean.dumpHeap(file.toString(), live);
            } catch (IOException | RuntimeException e) {
                delete(file);
                throw e;
            }
            return file;
        } finally {
            lock.unlock();
        }
    }

    public static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
            Path dir = file.getParent();
            if (dir != null && dir.getFileName().toString().startsWith("heimdall-heap-")) {
                Files.deleteIfExists(dir);
            }
        } catch (IOException ignored) {
        }
    }
}
