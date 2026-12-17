package com.fischer.heimdall.metrics;

/**
 * What the container (cgroup) allows this process, which is what really matters inside
 * Docker or Kubernetes: the machine's RAM and cores are not the process's.
 *
 * @param source        "cgroup v2", "cgroup v1", or null outside a cgroup with limits
 * @param memoryLimitMb null when unlimited
 * @param memoryUsedMb  the cgroup's own count (includes page cache), null when unknown
 * @param cpuLimit      in cores, e.g. 1.5; null when unlimited
 */
public record ContainerLimits(String source, Double memoryLimitMb, Double memoryUsedMb, Double cpuLimit) {

    public static final ContainerLimits NONE = new ContainerLimits(null, null, null, null);
}
