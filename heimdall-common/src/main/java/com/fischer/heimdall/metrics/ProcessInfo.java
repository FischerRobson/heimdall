package com.fischer.heimdall.metrics;

/**
 * Class loading and file descriptors. The descriptor counts are null where the JVM
 * doesn't report them (Windows).
 */
public record ProcessInfo(
        int classesLoaded,
        long classesUnloaded,
        long classesLoadedTotal,
        Long openFileDescriptors,
        Long maxFileDescriptors
) {}
