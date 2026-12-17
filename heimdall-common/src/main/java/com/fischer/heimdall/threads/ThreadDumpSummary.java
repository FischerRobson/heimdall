package com.fischer.heimdall.threads;

import lombok.Builder;
import lombok.Getter;

import java.time.Instant;
import java.util.Map;

@Getter
@Builder
public class ThreadDumpSummary {
    private String id;
    private Instant timestamp;
    private int threadCount;
    private int deadlockedThreadCount;
    private Map<String, Integer> stateCounts;
}
