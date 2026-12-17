package com.fischer.heimdall.jvm;

import io.quarkus.arc.DefaultBean;
import jakarta.enterprise.context.ApplicationScoped;

@DefaultBean
@ApplicationScoped
public class LocalJvmSource extends PlatformJvmSource {
}
