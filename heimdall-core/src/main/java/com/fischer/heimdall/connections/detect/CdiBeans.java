package com.fischer.heimdall.connections.detect;

import jakarta.enterprise.inject.spi.BeanManager;

import java.util.List;

/** Looks for client beans by class name, so a library that is not on the classpath is simply absent. */
final class CdiBeans {

    private CdiBeans() {}

    /** True when the CDI container has a bean for at least one of the named types. */
    static boolean anyPresent(BeanManager beanManager, List<String> typeNames) {
        for (String typeName : typeNames) {
            try {
                Class<?> type = Class.forName(typeName);
                if (!beanManager.getBeans(type).isEmpty()) return true;
            } catch (ClassNotFoundException | LinkageError ignored) {
                // the library is not here
            } catch (RuntimeException ignored) {
                // the container could not answer for this type
            }
        }
        return false;
    }
}
