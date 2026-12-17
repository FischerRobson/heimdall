package com.fischer.heimdall.metrics;

import com.fischer.heimdall.jvm.JvmSource;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;

/** heimdall-common's plain helpers, as beans. */
@ApplicationScoped
public class MetricsHelpers {

    @Produces
    @ApplicationScoped
    ThreadCpuSampler threadCpuSampler(JvmSource source) {
        return new ThreadCpuSampler(source);
    }

    @Produces
    @ApplicationScoped
    ContainerLimitsReader containerLimitsReader() {
        return new ContainerLimitsReader();
    }
}
