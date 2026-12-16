package com.fischer.heimdall.docker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.dockerjava.api.model.CpuStatsConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DockerCpuCountTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static CpuStatsConfig cpuStats(String json) throws Exception {
        return MAPPER.readValue(json, CpuStatsConfig.class);
    }

    @Test
    void usesOnlineCpusWhenReported() throws Exception {
        assertEquals(8, DockerService.cpuCount(cpuStats(
                "{\"online_cpus\": 8, \"cpu_usage\": {\"percpu_usage\": [1, 2]}}")));
    }

    @Test
    void fallsBackToPerCpuCountersWhenOnlineCpusIsMissing() throws Exception {
        assertEquals(4, DockerService.cpuCount(cpuStats(
                "{\"cpu_usage\": {\"total_usage\": 10, \"percpu_usage\": [1, 2, 3, 4]}}")));
    }

    @Test
    void fallsBackToOneWhenNothingIsReported() throws Exception {
        assertEquals(1, DockerService.cpuCount(cpuStats("{\"cpu_usage\": {\"total_usage\": 10}}")));
    }
}
