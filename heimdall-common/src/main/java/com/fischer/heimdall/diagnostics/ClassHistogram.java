package com.fischer.heimdall.diagnostics;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class ClassHistogram {
    private final boolean live;
    private final long tookMs;
    private final int classes;
    private final long totalInstances;
    private final long totalBytes;
    private final List<Entry> top;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class Entry {
        private final String className;
        private final String module;
        private final long instances;
        private final long bytes;
    }

    private static final Pattern ROW = Pattern.compile("^\\s*\\d+:\\s+(\\d+)\\s+(\\d+)\\s+(\\S+)(?:\\s+\\((.*)\\))?\\s*$");

    private static final Pattern TOTAL = Pattern.compile("^\\s*Total\\s+(\\d+)\\s+(\\d+)\\s*$");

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
        entries.sort(Comparator.comparingLong(Entry::getBytes).reversed());
        int classes = entries.size();
        List<Entry> top = entries.size() > limit ? List.copyOf(entries.subList(0, limit)) : List.copyOf(entries);
        return new ClassHistogram(live, tookMs, classes, totalInstances, totalBytes, top);
    }
}
