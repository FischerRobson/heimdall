package com.fischer.heimdall.diagnostics;







import javax.management.MBeanServerConnection;
import javax.management.ObjectName;

final class DiagnosticCommands {
    private static final String[] SIGNATURE = {String[].class.getName()};

    private DiagnosticCommands() {}

    static boolean available(MBeanServerConnection server) {
        try {
            return server.isRegistered(name());
        } catch (Exception | LinkageError e) {
            return false;
        }
    }

    static String run(MBeanServerConnection server, String operation, String... args) {
        try {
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
