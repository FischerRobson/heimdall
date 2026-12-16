package com.fischer.heimdall.diagnostics;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Summary of a full thread dump ({@code HotSpotDiagnosticMXBean.dumpThreads}, JSON),
 * which, unlike {@code ThreadMXBean}, includes virtual threads: threads per container
 * (executor), and threads grouped by identical stack — a thousand virtual threads parked
 * at the same line become one row with a count.
 */
public record VirtualThreadsDump(String time, int totalThreads, int virtualThreads, List<Container> containers,
                                 List<StackGroup> stacks) {

    public record Container(String name, int threads, int virtualThreads) {}

    public record StackGroup(int count, boolean virtual, List<String> sampleNames, List<String> stack) {}

    static final int MAX_GROUPS = 100;
    static final int MAX_FRAMES = 40;

    static VirtualThreadsDump parse(String json, ObjectMapper mapper) throws java.io.IOException {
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
        containers.sort(Comparator.comparingInt(Container::threads).reversed());
        List<StackGroup> groups = new ArrayList<>();
        namesByStack.forEach((stack, names) -> groups.add(new StackGroup(names.size(), virtualByStack.get(stack),
                names.subList(0, Math.min(5, names.size())), stack)));
        groups.sort(Comparator.comparingInt(StackGroup::count).reversed());
        return new VirtualThreadsDump(dump.path("time").asText(null), total, virtual, containers,
                groups.size() > MAX_GROUPS ? List.copyOf(groups.subList(0, MAX_GROUPS)) : groups);
    }

    // JDK 25 says so ("virtual": true); JDK 21 doesn't, but every virtual thread's stack
    // starts at VirtualThread.run (the bottom frame), parked or running
    private static boolean isVirtual(JsonNode thread) {
        if (thread.has("virtual")) return thread.path("virtual").asBoolean();
        for (JsonNode frame : thread.path("stack")) {
            if (frame.asText().contains("java.lang.VirtualThread.run(")) return true;
        }
        return false;
    }
}
