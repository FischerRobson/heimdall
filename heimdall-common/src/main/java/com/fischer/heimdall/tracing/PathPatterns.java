package com.fischer.heimdall.tracing;







import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public final class PathPatterns {
    private static final PathPatterns NONE = new PathPatterns(null);

    private final Pattern pattern;

    private PathPatterns(Pattern pattern) {
        this.pattern = pattern;
    }

    public static PathPatterns of(List<String> globs) {
        if (globs == null) return NONE;
        String alternatives = globs.stream()
                .filter(Objects::nonNull)
                .map(String::strip)
                .filter(g -> !g.isEmpty())
                .map(PathPatterns::toRegex)
                .collect(Collectors.joining("|"));
        return alternatives.isEmpty() ? NONE : new PathPatterns(Pattern.compile(alternatives));
    }

    public boolean matches(String path) {
        if (pattern == null || path == null) return false;
        String normalized = path.length() > 1 && path.endsWith("/") ? path.substring(0, path.length() - 1) : path;
        if (!normalized.startsWith("/")) normalized = "/" + normalized;
        return pattern.matcher(normalized).matches();
    }

    static String toRegex(String glob) {
        String g = glob.startsWith("/") ? glob : "/" + glob;
        if (g.length() > 1 && g.endsWith("/")) g = g.substring(0, g.length() - 1);
        StringBuilder regex = new StringBuilder("(?:");
        for (int i = 0; i < g.length(); i++) {
            char c = g.charAt(i);
            if (c == '*') {
                boolean doubleStar = i + 1 < g.length() && g.charAt(i + 1) == '*';
                if (doubleStar) {
                    boolean afterSlash = regex.length() > 3 && regex.charAt(regex.length() - 1) == '/';
                    if (afterSlash && i + 2 == g.length()) {
                        regex.setLength(regex.length() - 1);
                        regex.append("(?:/.*)?");
                    } else {
                        regex.append(".*");
                    }
                    i++;
                } else {
                    regex.append("[^/]*");
                }
            } else if (c == '?') {
                regex.append("[^/]");
            } else if (Character.isLetterOrDigit(c) || c == '/' || c == '-' || c == '_') {
                regex.append(c);
            } else {
                regex.append('\\').append(c);
            }
        }
        return regex.append(')').toString();
    }
}
