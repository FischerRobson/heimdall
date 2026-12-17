package com.fischer.heimdall.beans;







import java.util.List;

public record BeanStatsView(
        String id,
        String name,
        long calls,
        long errors,
        double avgMs,
        double maxMs,
        MethodStats.Health health,
        List<MethodStatsView> methods
) {}
