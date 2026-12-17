package com.fischer.heimdall.jvm;

import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

import javax.management.MBeanServerConnection;
import java.lang.management.ManagementFactory;
import java.lang.management.PlatformManagedObject;
import java.util.List;

/** The JVM Heimdall runs in: the platform MXBeans themselves, no proxies. */
@DefaultBean
@ApplicationScoped
public class LocalJvmSource implements JvmSource {

    @Override
    public boolean local() {
        return true;
    }

    @Override
    public String name() {
        return "this JVM";
    }

    @Override
    public MBeanServerConnection connection() {
        return ManagementFactory.getPlatformMBeanServer();
    }

    @Override
    public <T extends PlatformManagedObject> T mxBean(Class<T> type) {
        return ManagementFactory.getPlatformMXBean(type);
    }

    @Override
    public <T extends PlatformManagedObject> List<T> mxBeans(Class<T> type) {
        return ManagementFactory.getPlatformMXBeans(type);
    }
}
