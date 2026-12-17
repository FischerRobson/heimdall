package com.fischer.heimdall.metrics;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class MemoryPoolsInfo {
    private final double nonHeapUsedMb;
    private final double nonHeapCommittedMb;
    private final double metaspaceUsedMb;
    private final Double metaspaceMaxMb;
    private final double directUsedMb;
    private final double directCapacityMb;
    private final List<Pool> pools;
    private final List<Buffer> buffers;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class Pool {
        private final String name;
        private final String type;
        private final double usedMb;
        private final double committedMb;
        private final Double maxMb;
    }

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class Buffer {
        private final String name;
        private final long count;
        private final double usedMb;
        private final double capacityMb;
    }
}
