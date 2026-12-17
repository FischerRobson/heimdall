package com.fischer.heimdall.diagnostics;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class NativeMemory {
    private final boolean enabled;
    private final long reservedBytes;
    private final long committedBytes;
    private final List<Category> categories;

    @Getter
    @AllArgsConstructor
    @EqualsAndHashCode
    @ToString
    public static class Category {
        private final String name;
        private final long reservedBytes;
        private final long committedBytes;
    }

    static final NativeMemory DISABLED = new NativeMemory(false, 0, 0, List.of());

    private static final Pattern TOTAL = Pattern.compile("^Total:\\s+reserved=(\\d+)KB,\\s+committed=(\\d+)KB.*");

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
        categories.sort((a, b) -> Long.compare(b.getCommittedBytes(), a.getCommittedBytes()));
        return new NativeMemory(true, reserved, committed, categories);
    }

    private static long kb(String value) {
        return Long.parseLong(value) * 1024;
    }
}
