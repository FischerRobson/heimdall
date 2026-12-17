package com.fischer.heimdall.diagnostics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class VirtualThreadsDump {
    private final String time;
    private final int totalThreads;
    private final int virtualThreads;
    private final List<Container> containers;
    private final List<StackGroup> stacks;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class Container {
        private final String name;
        private final int threads;
        private final int virtualThreads;
    }

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class StackGroup {
        private final int count;
        private final boolean virtual;
        private final List<String> sampleNames;
        private final List<String> stack;
    }

    static final int MAX_GROUPS = 100;
    static final int MAX_FRAMES = 40;

    static VirtualThreadsDump parse(String json, ObjectMapper mapper) throws IOException {
        JsonNode dump = mapper.readTree(json).path("threadDump");
        List<Container> containers = new ArrayList<>();
        Map<List<String>, List<String>> namesByStack = new LinkedHashMap<>();
        Map<List<String>, Boolean> virtualByStack = new LinkedHashMap<>();
        int total = 0;
        int virtual = 0;
        for (JsonNode container : dump.path("threadContainers")) {
            String name = container.path("container").asText("?");
            int count = 0;
            int virtualCount = 0;
            for (JsonNode thread : container.path("threads")) {
                count++;
                boolean isVirtual = isVirtual(thread);
                if (isVirtual) virtualCount++;
                List<String> stack = new ArrayList<>();
                for (JsonNode frame : thread.path("stack")) {
                    if (stack.size() >= MAX_FRAMES) break;
                    stack.add(frame.asText());
                }
                String threadName = thread.path("name").asText("");
                namesByStack.computeIfAbsent(stack, k -> new ArrayList<>())
                        .add(threadName.isEmpty() ? "#" + thread.path("tid").asText() : threadName);
                virtualByStack.merge(stack, isVirtual, Boolean::logicalOr);
            }
            total += count;
            virtual += virtualCount;
            if (count > 0) containers.add(new Container(name, count, virtualCount));
        }
        containers.sort(Comparator.comparingInt(Container::getThreads).reversed());
        List<StackGroup> groups = new ArrayList<>();
        namesByStack.forEach((stack, names) -> groups.add(new StackGroup(names.size(), virtualByStack.get(stack),
                names.subList(0, Math.min(5, names.size())), stack)));
        groups.sort(Comparator.comparingInt(StackGroup::getCount).reversed());
        return new VirtualThreadsDump(dump.path("time").asText(null), total, virtual, containers,
                groups.size() > MAX_GROUPS ? List.copyOf(groups.subList(0, MAX_GROUPS)) : groups);
    }

    private static boolean isVirtual(JsonNode thread) {
        if (thread.has("virtual")) return thread.path("virtual").asBoolean();
        for (JsonNode frame : thread.path("stack")) {
            if (frame.asText().contains("java.lang.VirtualThread.run(")) return true;
        }
        return false;
    }
}
