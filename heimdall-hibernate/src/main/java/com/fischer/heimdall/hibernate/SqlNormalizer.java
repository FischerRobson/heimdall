package com.fischer.heimdall.hibernate;

import java.util.regex.Pattern;

/**
 * One shape per statement, whatever its values: literals become {@code ?}, IN lists
 * collapse, whitespace folds. Hibernate already binds parameters as {@code ?}, so values
 * are never seen; literals written into the SQL are removed here, so they never show either.
 */
public final class SqlNormalizer {

    static final int MAX_LENGTH = 2000;

    private static final Pattern STRING = Pattern.compile("'(?:[^']|'')*'");
    private static final Pattern NUMBER = Pattern.compile("(?<![\\w.])-?\\d+(?:\\.\\d+)?(?![\\w.])");
    private static final Pattern IN_LIST = Pattern.compile("\\(\\s*\\?(?:\\s*,\\s*\\?)+\\s*\\)");
    private static final Pattern SPACES = Pattern.compile("\\s+");

    private SqlNormalizer() {}

    public static String normalize(String sql) {
        if (sql == null) return "";
        String s = STRING.matcher(sql).replaceAll("?");
        s = NUMBER.matcher(s).replaceAll("?");
        s = SPACES.matcher(s).replaceAll(" ").trim();
        s = IN_LIST.matcher(s).replaceAll("(?, …)");
        return s.length() > MAX_LENGTH ? s.substring(0, MAX_LENGTH) + "…" : s;
    }

    /** select, insert, update, delete, call... */
    public static String verb(String normalized) {
        int space = normalized.indexOf(' ');
        return (space < 0 ? normalized : normalized.substring(0, space)).toLowerCase();
    }
}
