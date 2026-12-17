package com.fischer.heimdall.connections.detect;

import jakarta.enterprise.inject.spi.BeanManager;

import java.util.List;

final class CdiBeans {
    private CdiBeans() {}

    static boolean anyPresent(BeanManager beanManager, List<String> typeNames) {
        for (String typeName : typeNames) {
            try {
                Class<?> type = Class.forName(typeName);
                if (!beanManager.getBeans(type).isEmpty()) return true;
            } catch (ClassNotFoundException | LinkageError ignored) {
            } catch (RuntimeException ignored) {
            }
        }
        return false;
    }
}
