package com.fischer.heimdall.metrics;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class ProcessInfo {
    private final int classesLoaded;
    private final long classesUnloaded;
    private final long classesLoadedTotal;
    private final Long openFileDescriptors;
    private final Long maxFileDescriptors;
}
