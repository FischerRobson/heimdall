package com.fischer.heimdall.jvm;

/**
 * Tells JMX clients this JVM runs Heimdall, and where its dashboard is, so
 * heimdall-standalone and Heimdall Desktop can offer the full dashboard (traces, beans,
 * logs...) instead of what JMX alone shows.
 */
public interface DashboardMBean {

    /** http://localhost:8080/heimdall/ as this application serves it. */
    String getUrl();

    String getVersion();

    /** Whether the dashboard asks for a token or the application's sign-in. */
    boolean isProtected();
}
