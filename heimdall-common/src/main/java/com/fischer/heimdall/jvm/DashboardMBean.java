package com.fischer.heimdall.jvm;

public interface DashboardMBean {
    String getUrl();

    String getVersion();

    boolean isProtected();
}
