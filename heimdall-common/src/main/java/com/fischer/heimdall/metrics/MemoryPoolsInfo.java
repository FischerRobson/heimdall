package com.fischer.heimdall.metrics;







import java.util.List;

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
    public record Pool(String name, String type, double usedMb, double committedMb, Double maxMb) {}

    public record Buffer(String name, long count, double usedMb, double capacityMb) {}
}
