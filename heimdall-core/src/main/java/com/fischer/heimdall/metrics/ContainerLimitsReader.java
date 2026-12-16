package com.fischer.heimdall.metrics;

import jakarta.enterprise.context.ApplicationScoped;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

/**
 * Reads the container limits from the cgroup filesystem (v2, then v1). Limits rarely
 * change, so the result is kept for a minute; files that don't exist (not Linux, not
 * in a container, no limit) simply mean "no limit".
 */
@ApplicationScoped
public class ContainerLimitsReader {

    private static final long CACHE_MS = 60_000;
    // cgroup v1 writes a page-aligned Long.MAX_VALUE for "no limit"
    private static final long V1_UNLIMITED = 1L << 60;

    private final Path root;
    private final Path selfCgroup;

    private volatile ContainerLimits cached;
    private volatile long cachedAt;

    public ContainerLimitsReader() {
        this(Path.of("/sys/fs/cgroup"), Path.of("/proc/self/cgroup"));
    }

    // for tests: a fake cgroup tree
    public ContainerLimitsReader(Path root, Path selfCgroup) {
        this.root = root;
        this.selfCgroup = selfCgroup;
    }

    public ContainerLimits read() {
        long now = System.currentTimeMillis();
        ContainerLimits current = cached;
        if (current == null || now - cachedAt > CACHE_MS) {
            current = readNow();
            cached = current;
            cachedAt = now;
        }
        return current;
    }

    ContainerLimits readNow() {
        try {
            if (Files.exists(root.resolve("cgroup.controllers"))) return readV2();
            if (Files.isDirectory(root.resolve("memory"))) return readV1();
        } catch (RuntimeException e) {
            // an unexpected format must never break the metrics snapshot
        }
        return ContainerLimits.NONE;
    }

    private ContainerLimits readV2() {
        Path dir = root.resolve(v2Path());
        if (!Files.exists(dir.resolve("memory.max"))) dir = root;   // namespaced: our cgroup is the root
        Double memLimit = read(dir.resolve("memory.max")).filter(v -> !v.equals("max")).map(ContainerLimitsReader::toMb).orElse(null);
        Double memUsed = read(dir.resolve("memory.current")).map(ContainerLimitsReader::toMb).orElse(null);
        Double cpu = read(dir.resolve("cpu.max")).map(v -> {
            String[] parts = v.split("\\s+");
            if (parts.length < 2 || parts[0].equals("max")) return null;
            return round(Double.parseDouble(parts[0]) / Double.parseDouble(parts[1]));
        }).orElse(null);
        return limits("cgroup v2", memLimit, memUsed, cpu);
    }

    private ContainerLimits readV1() {
        Double memLimit = read(root.resolve("memory/memory.limit_in_bytes"))
                .filter(v -> Long.parseLong(v) < V1_UNLIMITED).map(ContainerLimitsReader::toMb).orElse(null);
        Double memUsed = read(root.resolve("memory/memory.usage_in_bytes")).map(ContainerLimitsReader::toMb).orElse(null);
        Double cpu = null;
        Optional<String> quota = read(root.resolve("cpu/cpu.cfs_quota_us"));
        Optional<String> period = read(root.resolve("cpu/cpu.cfs_period_us"));
        if (quota.isPresent() && period.isPresent() && Long.parseLong(quota.get()) > 0) {
            cpu = round(Double.parseDouble(quota.get()) / Double.parseDouble(period.get()));
        }
        return limits("cgroup v1", memLimit, memUsed, cpu);
    }

    private static ContainerLimits limits(String source, Double memLimit, Double memUsed, Double cpu) {
        // a cgroup without any limit is just the machine: report nothing
        if (memLimit == null && cpu == null) return ContainerLimits.NONE;
        return new ContainerLimits(source, memLimit, memUsed, cpu);
    }

    /** "0::/kubepods/pod1/abc" → "kubepods/pod1/abc" */
    private String v2Path() {
        try {
            List<String> lines = Files.readAllLines(selfCgroup);
            for (String line : lines) {
                if (line.startsWith("0::")) return line.substring(3).replaceFirst("^/+", "");
            }
        } catch (IOException | RuntimeException ignored) {
            // no /proc: use the root
        }
        return "";
    }

    private static Optional<String> read(Path file) {
        try {
            return Files.exists(file) ? Optional.of(Files.readString(file).trim()) : Optional.empty();
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static double toMb(String bytes) {
        return round(Long.parseLong(bytes) / 1024.0 / 1024.0);
    }

    private static double round(double value) {
        return Math.round(value * 10.0) / 10.0;
    }
}
