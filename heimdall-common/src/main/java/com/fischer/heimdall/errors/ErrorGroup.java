package com.fischer.heimdall.errors;







import java.util.List;
import java.util.Set;

public record ErrorGroup(
        String id,
        String kind,
        String type,
        String location,
        String message,
        long count,
        long lastMinute,
        long firstSeen,
        long lastSeen,
        Set<String> sources,
        List<String> traceIds,
        List<String> stack) {}
