package com.fischer.heimdall.jvm;

/** This JVM, for code built outside a container (unit tests, the Spring Boot starter). */
public final class JvmSources {

    public static final JvmSource LOCAL = new PlatformJvmSource();

    private JvmSources() {}
}
