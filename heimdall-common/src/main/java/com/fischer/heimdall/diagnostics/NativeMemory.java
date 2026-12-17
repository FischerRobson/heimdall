package com.fischer.heimdall.diagnostics;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Native memory by category, from {@code VM.native_memory summary} — only when the JVM
 * runs with {@code -XX:NativeMemoryTracking=summary} (or {@code detail}).
 */
public record NativeMemory(boolean enabled, long reservedBytes, long committedBytes, List<Category> categories) {

    public record Category(String name, long reservedBytes, long committedBytes) {}

    static final NativeMemory DISABLED = new NativeMemory(false, 0, 0, List.of());

    // Total: reserved=5524736KB, committed=357244KB
    private static final Pattern TOTAL = Pattern.compile("^Total:\\s+reserved=(\\d+)KB,\\s+committed=(\\d+)KB.*");
    // -                 Java Heap (reserved=3977216KB, committed=251904KB)
    private static final Pattern CATEGORY = Pattern.compile("^-\\s+(.+?)\\s+\\(reserved=(\\d+)KB,\\s+committed=(\\d+)KB\\)\\s*$");

    static NativeMemory parse(String output) {
        if (output == null || !output.contains("Native Memory Tracking")) return DISABLED;
        long reserved = 0;
        long committed = 0;
        List<Category> categories = new ArrayList<>();
        for (String raw : output.split("\n")) {
            String line = raw.trim();
            Matcher total = TOTAL.matcher(line);
            if (total.matches()) {
                reserved = kb(total.group(1));
                committed = kb(total.group(2));
                continue;
            }
            Matcher category = CATEGORY.matcher(line);
            if (category.matches()) {
                categories.add(new Category(category.group(1), kb(category.group(2)), kb(category.group(3))));
            }
        }
        categories.sort((a, b) -> Long.compare(b.committedBytes(), a.committedBytes()));
        return new NativeMemory(true, reserved, committed, categories);
    }

    private static long kb(String value) {
        return Long.parseLong(value) * 1024;
    }
}
