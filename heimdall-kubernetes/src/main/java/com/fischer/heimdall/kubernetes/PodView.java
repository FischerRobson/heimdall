package com.fischer.heimdall.kubernetes;







import java.util.List;
import java.util.Map;

public record PodView(
        String name, String namespace, String phase, String node, String podIp, String startTime,
        boolean self, int restarts, Map<String, String> labels,
        List<ContainerView> containers, List<EventView> events) {
    public record ContainerView(
            String name, String image, boolean ready, int restarts, String state, String lastTermination,
            Map<String, String> requests, Map<String, String> limits, Map<String, String> probes) {}

    public record EventView(String type, String reason, String message, Integer count, String lastSeen) {}
}
