package com.fischer.heimdall.tracing;

import java.lang.annotation.Annotation;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * heimdall.tracing.include: class name globs ({@code com.acme.**} any depth,
 * {@code *} within one package segment, e.g. {@code com.acme.**.*Handler}) and annotations
 * ({@code @com.acme.Traced}, on the class). Answers are cached per class: the interceptor
 * asks on every call.
 */
public final class ClassMatcher {

    private static final ClassMatcher NONE = new ClassMatcher(List.of(), List.of());

    private final List<Pattern> globs;
    private final List<String> annotations;
    private final Map<Class<?>, Boolean> cache = new ConcurrentHashMap<>();

    private ClassMatcher(List<Pattern> globs, List<String> annotations) {
        this.globs = globs;
        this.annotations = annotations;
    }

    static ClassMatcher of(List<String> entries) {
        if (entries == null || entries.isEmpty()) return NONE;
        List<Pattern> globs = new ArrayList<>();
        List<String> annotations = new ArrayList<>();
        for (String raw : entries) {
            String entry = raw == null ? "" : raw.trim();
            if (entry.isEmpty()) continue;
            if (entry.startsWith("@")) annotations.add(entry.substring(1));
            else globs.add(glob(entry));
        }
        return new ClassMatcher(List.copyOf(globs), List.copyOf(annotations));
    }

    public static Pattern glob(String glob) {
        StringBuilder regex = new StringBuilder();
        for (int i = 0; i < glob.length(); i++) {
            char c = glob.charAt(i);
            if (glob.startsWith("**.", i)) {
                // any number of packages, none included: com.acme.**.*Handler matches com.acme.XHandler
                regex.append("(?:.*\\.)?");
                i += 2;
            } else if (c == '*' && i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
                regex.append(".*");
                i++;
            } else if (c == '*') {
                regex.append("[^.]*");
            } else if (c == '?') {
                regex.append("[^.]");
            } else {
                regex.append(Pattern.quote(String.valueOf(c)));
            }
        }
        return Pattern.compile(regex.toString());
    }

    boolean matches(Class<?> type) {
        if (globs.isEmpty() && annotations.isEmpty()) return false;
        return cache.computeIfAbsent(type, this::compute);
    }

    private boolean compute(Class<?> type) {
        for (Pattern glob : globs) {
            if (glob.matcher(type.getName()).matches()) return true;
        }
        for (Annotation annotation : type.getAnnotations()) {
            if (annotations.contains(annotation.annotationType().getName())) return true;
        }
        return false;
    }
}
