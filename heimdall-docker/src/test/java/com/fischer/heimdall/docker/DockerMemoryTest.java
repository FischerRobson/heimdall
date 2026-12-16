package com.fischer.heimdall.docker;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.github.dockerjava.api.model.MemoryStatsConfig;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DockerMemoryTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static long used(String json) throws Exception {
        return DockerService.memoryUsed(MAPPER.readValue(json, MemoryStatsConfig.class));
    }

    @Test
    void cgroupV2DiscountsInactiveFile() throws Exception {
        assertEquals(700, used("{\"usage\": 1000, \"stats\": {\"inactive_file\": 300}}"));
    }

    @Test
    void cgroupV1DiscountsTotalInactiveFile() throws Exception {
        assertEquals(600, used("{\"usage\": 1000, \"stats\": {\"total_inactive_file\": 400, \"inactive_file\": 300}}"));
    }

    @Test
    void withoutDetailTheUsageStands() throws Exception {
        assertEquals(1000, used("{\"usage\": 1000}"));
        assertEquals(1000, used("{\"usage\": 1000, \"stats\": {\"inactive_file\": 5000}}"));
        assertEquals(0, used("{}"));
    }
}
