package com.fischer.heimdall.jvm;

import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

/** This JVM, unless an application (heimdall-standalone) provides another JvmSource. */
@DefaultBean
@ApplicationScoped
public class LocalJvmSource extends PlatformJvmSource {
}
