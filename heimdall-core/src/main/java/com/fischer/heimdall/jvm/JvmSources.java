package com.fischer.heimdall.jvm;

/** For code built outside CDI (unit tests): this JVM. */
public final class JvmSources {

    public static final JvmSource LOCAL = new LocalJvmSource();

    private JvmSources() {}
}
