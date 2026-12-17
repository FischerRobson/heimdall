package com.fischer.heimdall.metrics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ContainerLimitsReaderTest {
    @TempDir
    Path root;

    private Path write(String relative, String content) throws IOException {
        Path file = root.resolve(relative);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content + "\n");
        return file;
    }

    @Test
    void cgroupV2WithLimits() throws IOException {
        write("cgroup.controllers", "cpu memory");
        write("memory.max", String.valueOf(512L * 1024 * 1024));
        write("memory.current", String.valueOf(128L * 1024 * 1024));
        write("cpu.max", "150000 100000");
        Path self = write("proc/self-cgroup", "0::/");

        ContainerLimits limits = new ContainerLimitsReader(root, self).readNow();
        assertEquals("cgroup v2", limits.getSource());
        assertEquals(512.0, limits.getMemoryLimitMb());
        assertEquals(128.0, limits.getMemoryUsedMb());
        assertEquals(1.5, limits.getCpuLimit());
    }

    @Test
    void cgroupV2NestedPath() throws IOException {
        write("cgroup.controllers", "cpu memory");
        write("kubepods/pod1/memory.max", String.valueOf(256L * 1024 * 1024));
        write("kubepods/pod1/cpu.max", "max 100000");
        Path self = write("proc/self-cgroup", "0::/kubepods/pod1");

        ContainerLimits limits = new ContainerLimitsReader(root, self).readNow();
        assertEquals(256.0, limits.getMemoryLimitMb());
        assertNull(limits.getCpuLimit());
    }

    @Test
    void cgroupV2WithoutLimitsIsNone() throws IOException {
        write("cgroup.controllers", "cpu memory");
        write("memory.max", "max");
        write("cpu.max", "max 100000");
        Path self = write("proc/self-cgroup", "0::/");

        assertEquals(ContainerLimits.NONE, new ContainerLimitsReader(root, self).readNow());
    }

    @Test
    void cgroupV1() throws IOException {
        write("memory/memory.limit_in_bytes", String.valueOf(1024L * 1024 * 1024));
        write("memory/memory.usage_in_bytes", String.valueOf(100L * 1024 * 1024));
        write("cpu/cpu.cfs_quota_us", "200000");
        write("cpu/cpu.cfs_period_us", "100000");

        ContainerLimits limits = new ContainerLimitsReader(root, root.resolve("missing")).readNow();
        assertEquals("cgroup v1", limits.getSource());
        assertEquals(1024.0, limits.getMemoryLimitMb());
        assertEquals(2.0, limits.getCpuLimit());
    }

    @Test
    void cgroupV1Unlimited() throws IOException {
        write("memory/memory.limit_in_bytes", "9223372036854771712");
        write("cpu/cpu.cfs_quota_us", "-1");
        write("cpu/cpu.cfs_period_us", "100000");

        assertEquals(ContainerLimits.NONE, new ContainerLimitsReader(root, root.resolve("missing")).readNow());
    }

    @Test
    void noCgroupAtAll() {
        assertEquals(ContainerLimits.NONE, new ContainerLimitsReader(root.resolve("nothing"), root.resolve("x")).readNow());
    }

    @Test
    void garbageNeverThrows() throws IOException {
        write("cgroup.controllers", "cpu memory");
        write("memory.max", "not-a-number");
        Path self = write("proc/self-cgroup", "0::/");
        assertEquals(ContainerLimits.NONE, new ContainerLimitsReader(root, self).readNow());
    }
}
