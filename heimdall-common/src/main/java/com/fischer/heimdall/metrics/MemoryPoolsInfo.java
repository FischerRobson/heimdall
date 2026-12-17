package com.fischer.heimdall.metrics;

import java.util.List;

/**
 * Memory beyond the heap total: every pool (eden, survivor, old, metaspace, code
 * cache…) and the NIO buffer pools, where direct memory used by Netty and Vert.x lives.
 * Sizes in MB; a null max means the pool has no limit.
 */
public record MemoryPoolsInfo(
        double nonHeapUsedMb,
        double nonHeapCommittedMb,
        double metaspaceUsedMb,
        Double metaspaceMaxMb,
        double directUsedMb,
        double directCapacityMb,
        List<Pool> pools,
        List<Buffer> buffers
) {
    /** {@code type} is HEAP or NON_HEAP. */
    public record Pool(String name, String type, double usedMb, double committedMb, Double maxMb) {}

    /** "direct" or "mapped" (plus "mapped - 'non-volatile memory'" on recent JDKs). */
    public record Buffer(String name, long count, double usedMb, double capacityMb) {}
}
