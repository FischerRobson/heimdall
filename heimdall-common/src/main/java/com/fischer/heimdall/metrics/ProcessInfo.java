package com.fischer.heimdall.metrics;

public record ProcessInfo(
        int classesLoaded,
        long classesUnloaded,
        long classesLoadedTotal,
        Long openFileDescriptors,
        Long maxFileDescriptors
) {}
