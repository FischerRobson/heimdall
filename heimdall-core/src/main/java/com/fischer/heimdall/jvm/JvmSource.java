package com.fischer.heimdall.jvm;

import com.sun.management.HotSpotDiagnosticMXBean;
import com.sun.management.OperatingSystemMXBean;
import com.sun.management.ThreadMXBean;
import com.sun.management.UnixOperatingSystemMXBean;

import javax.management.MBeanServerConnection;
import java.io.IOException;
import java.lang.management.BufferPoolMXBean;
import java.lang.management.ClassLoadingMXBean;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.PlatformManagedObject;
import java.lang.management.RuntimeMXBean;
import java.util.List;
import java.util.Optional;

/**
 * The JVM Heimdall reports on. By default the one it runs in ({@link LocalJvmSource});
 * heimdall-standalone replaces it with one reached over JMX, so the same metrics, thread
 * dumps and diagnostics work for any JVM. What can only be seen from inside (traces,
 * method stats, the bean graph, JFR, heap dump files) needs {@link #local()}.
 */
public interface JvmSource {

    /** True when this is the JVM Heimdall runs in. */
    boolean local();

    /** For the dashboard: "this JVM", or the remote target. */
    String name();

    /** Throws when a remote JVM can't be reached. */
    MBeanServerConnection connection() throws IOException;

    /** One platform MXBean: the real object locally, a proxy over the connection remotely. */
    <T extends PlatformManagedObject> T mxBean(Class<T> type);

    /** All platform MXBeans of a type (garbage collectors, memory pools, buffer pools). */
    <T extends PlatformManagedObject> List<T> mxBeans(Class<T> type);

    default MemoryMXBean memory() {
        return mxBean(MemoryMXBean.class);
    }

    default ThreadMXBean threads() {
        return mxBean(ThreadMXBean.class);
    }

    default RuntimeMXBean runtime() {
        return mxBean(RuntimeMXBean.class);
    }

    default OperatingSystemMXBean os() {
        return mxBean(OperatingSystemMXBean.class);
    }

    /** Open and max file descriptors: Unix only. */
    default Optional<UnixOperatingSystemMXBean> unixOs() {
        try {
            return Optional.ofNullable(mxBean(UnixOperatingSystemMXBean.class));
        } catch (IllegalArgumentException | UnsupportedOperationException e) {
            return Optional.empty();
        }
    }

    default ClassLoadingMXBean classLoading() {
        return mxBean(ClassLoadingMXBean.class);
    }

    default List<GarbageCollectorMXBean> garbageCollectors() {
        return mxBeans(GarbageCollectorMXBean.class);
    }

    default List<MemoryPoolMXBean> memoryPools() {
        return mxBeans(MemoryPoolMXBean.class);
    }

    default List<BufferPoolMXBean> bufferPools() {
        return mxBeans(BufferPoolMXBean.class);
    }

    /** Null when the JVM has none (some native images). */
    default HotSpotDiagnosticMXBean hotspot() {
        try {
            return mxBean(HotSpotDiagnosticMXBean.class);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

}
