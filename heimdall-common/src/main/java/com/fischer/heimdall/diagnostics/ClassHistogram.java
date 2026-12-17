package com.fischer.heimdall.diagnostics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Objects per class in the heap, from {@code GC.class_histogram}. With {@code live} the
 * JVM runs a full GC first and counts only reachable objects; without it, everything
 * currently in the heap (no GC, but garbage is counted).
 */
public record ClassHistogram(boolean live, long tookMs, int classes, long totalInstances, long totalBytes,
                             List<Entry> top) {

    public record Entry(String className, String module, long instances, long bytes) {}

    //    1:        121558        7713344  [B (java.base@21)
    private static final Pattern ROW = Pattern.compile("^\\s*\\d+:\\s+(\\d+)\\s+(\\d+)\\s+(\\S+)(?:\\s+\\((.*)\\))?\\s*$");
    // Total        508459       23414840
    private static final Pattern TOTAL = Pattern.compile("^\\s*Total\\s+(\\d+)\\s+(\\d+)\\s*$");

    /** Parses the command output; keeps the {@code limit} classes with the most bytes. */
    static ClassHistogram parse(String output, boolean live, long tookMs, int limit) {
        List<Entry> entries = new ArrayList<>();
        long totalInstances = 0;
        long totalBytes = 0;
        for (String line : output.split("\n")) {
            Matcher row = ROW.matcher(line);
            if (row.matches()) {
                entries.add(new Entry(row.group(3), row.group(4),
                        Long.parseLong(row.group(1)), Long.parseLong(row.group(2))));
                continue;
            }
            Matcher total = TOTAL.matcher(line);
            if (total.matches()) {
                totalInstances = Long.parseLong(total.group(1));
                totalBytes = Long.parseLong(total.group(2));
            }
        }
        entries.sort(Comparator.comparingLong(Entry::bytes).reversed());
        int classes = entries.size();
        List<Entry> top = entries.size() > limit ? List.copyOf(entries.subList(0, limit)) : List.copyOf(entries);
        return new ClassHistogram(live, tookMs, classes, totalInstances, totalBytes, top);
    }
}
