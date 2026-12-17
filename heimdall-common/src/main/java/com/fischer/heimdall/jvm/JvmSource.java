package com.fischer.heimdall.jvm;

import com.sun.management.HotSpotDiagnosticMXBean;
import com.sun.management.OperatingSystemMXBean;
import com.sun.management.ThreadMXBean;
import com.sun.management.UnixOperatingSystemMXBean;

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
import javax.management.MBeanServerConnection;

public interface JvmSource {
    boolean local();

    String name();

    MBeanServerConnection connection() throws IOException;

    <T extends PlatformManagedObject> T mxBean(Class<T> type);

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

    default HotSpotDiagnosticMXBean hotspot() {
        try {
            return mxBean(HotSpotDiagnosticMXBean.class);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }
}
