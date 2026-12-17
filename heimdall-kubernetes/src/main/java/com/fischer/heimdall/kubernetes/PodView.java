package com.fischer.heimdall.kubernetes;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;
import java.util.Map;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class PodView {
    private final String name;
    private final String namespace;
    private final String phase;
    private final String node;
    private final String podIp;
    private final String startTime;
    private final boolean self;
    private final int restarts;
    private final Map<String, String> labels;
    private final List<ContainerView> containers;
    private final List<EventView> events;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class ContainerView {
        private final String name;
        private final String image;
        private final boolean ready;
        private final int restarts;
        private final String state;
        private final String lastTermination;
        private final Map<String, String> requests;
        private final Map<String, String> limits;
        private final Map<String, String> probes;
    }

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class EventView {
        private final String type;
        private final String reason;
        private final String message;
        private final Integer count;
        private final String lastSeen;
    }
}
