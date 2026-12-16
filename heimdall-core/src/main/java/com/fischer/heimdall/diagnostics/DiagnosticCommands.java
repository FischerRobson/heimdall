package com.fischer.heimdall.diagnostics;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;

/**
 * The JVM's diagnostic commands — the same ones {@code jcmd} runs — through the
 * {@code com.sun.management:type=DiagnosticCommand} MBean. Missing on JVMs that don't
 * have it (some native images), which {@link #available()} reports.
 */
final class DiagnosticCommands {

    private static final String[] SIGNATURE = {String[].class.getName()};

    private DiagnosticCommands() {}

    static boolean available() {
        try {
            return ManagementFactory.getPlatformMBeanServer().isRegistered(name());
        } catch (Exception | LinkageError e) {
            return false;
        }
    }

    /** e.g. {@code run("gcClassHistogram", "-all")} for {@code jcmd <pid> GC.class_histogram -all}. */
    static String run(String operation, String... args) {
        try {
            MBeanServer server = ManagementFactory.getPlatformMBeanServer();
            Object result = server.invoke(name(), operation, new Object[]{args}, SIGNATURE);
            return result == null ? "" : result.toString();
        } catch (Exception e) {
            throw new UnsupportedOperationException("diagnostic command " + operation + " failed: " + e.getMessage(), e);
        }
    }

    private static ObjectName name() throws Exception {
        return new ObjectName("com.sun.management:type=DiagnosticCommand");
    }
}
