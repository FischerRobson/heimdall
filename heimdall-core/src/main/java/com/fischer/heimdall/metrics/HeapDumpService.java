package com.fischer.heimdall.metrics;

import com.sun.management.HotSpotDiagnosticMXBean;
import jakarta.enterprise.context.ApplicationScoped;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Writes a heap dump (.hprof) to a temporary file. The caller streams it and must
 * delete it afterwards with {@link #delete(Path)}.
 *
 * A heap dump holds every secret in memory, so it is written inside a fresh directory
 * only the JVM's user can open (rwx------): the HotSpot bean creates the file itself
 * with default permissions, which are usually readable by every user of the machine.
 *
 * A heap dump pauses the JVM while it is written and can be as large as the heap
 * itself — only one may run at a time.
 */
@ApplicationScoped
public class HeapDumpService {

    @jakarta.inject.Inject
    com.fischer.heimdall.jvm.JvmSource source;


    private final ReentrantLock lock = new ReentrantLock();

    /**
     * @param live true to dump only reachable objects (triggers a full GC first,
     *             smaller file); false to include unreachable objects too
     * @throws IllegalStateException if another dump is already running
     * @throws UnsupportedOperationException if the JVM has no HotSpot diagnostic bean
     *         (e.g. a GraalVM native image)
     */
    public Path dump(boolean live) throws IOException {
        if (!lock.tryLock()) {
            throw new IllegalStateException("A heap dump is already in progress");
        }
        try {
            // the file is written on the JVM's own machine: only this JVM can serve it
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

            // createTempDirectory makes it owner-only on POSIX systems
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

    /** Deletes a dump and the private directory it was written in. Safe to call twice. */
    public static void delete(Path file) {
        try {
            Files.deleteIfExists(file);
            Path dir = file.getParent();
            if (dir != null && dir.getFileName().toString().startsWith("heimdall-heap-")) {
                Files.deleteIfExists(dir);
            }
        } catch (IOException ignored) {
            // best effort — the end-of-request and JVM-exit cleanups try again
        }
    }
}
