package com.fischer.heimdall.tracing;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Hides secrets before anything reaches a trace: header, cookie, query parameter and
 * argument values, and fields inside JSON, form and XML bodies.
 *
 * Names are matched by fragment, after dropping case and separators, so "password",
 * "userPassword", "access_token", "X-Api-Key" and "client-secret" are all caught.
 * Over-redacting a harmless field is the safe way to be wrong.
 */
public final class Redactor {

    public static final String MASK = "***";

    private static final List<String> SENSITIVE_FRAGMENTS = List.of(
            "password", "passwd", "secret", "token", "apikey", "accesskey", "privatekey",
            "authorization", "credential", "cookie", "session", "signature", "jwt", "bearer");

    // "key": value — the value being a string, number, true, false or null
    private static final Pattern JSON_FIELD = Pattern.compile(
            "(\"((?:[^\"\\\\]|\\\\.)*)\"\\s*:\\s*)(\"(?:[^\"\\\\]|\\\\.)*\"|-?\\d[\\d.eE+-]*|true|false|null)");

    // <key>value</key>, attributes allowed on the opening tag
    private static final Pattern XML_ELEMENT = Pattern.compile(
            "(<([A-Za-z_][\\w.:-]*)(?:\\s[^>]*)?>)([^<]*)(</\\2\\s*>)");

    private Redactor() {}

    public static boolean isSensitiveName(String name) {
        if (name == null) return false;
        String normalized = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]", "");
        for (String fragment : SENSITIVE_FRAGMENTS) {
            if (normalized.contains(fragment)) return true;
        }
        return false;
    }

    /** The value itself, or the mask when its name is sensitive. */
    public static String value(String name, String value) {
        return isSensitiveName(name) ? MASK : value;
    }

    /**
     * Authorization-style header: keeps only the scheme ("Bearer ***"), which is all
     * the dashboard needs to tell the kind of credential. No part of the secret is kept.
     */
    public static String credentials(String value) {
        if (value == null || value.isBlank()) return MASK;
        int space = value.indexOf(' ');
        return space > 0 ? value.substring(0, space) + " " + MASK : MASK;
    }

    /** A request "Cookie" header: names stay, every value is masked. */
    public static String cookieHeader(String value) {
        if (value == null) return null;
        StringBuilder out = new StringBuilder();
        for (String pair : value.split(";")) {
            String trimmed = pair.trim();
            if (trimmed.isEmpty()) continue;
            if (!out.isEmpty()) out.append("; ");
            int eq = trimmed.indexOf('=');
            out.append(eq < 0 ? trimmed : trimmed.substring(0, eq) + "=" + MASK);
        }
        return out.toString();
    }

    /** A "Set-Cookie" header: the cookie's value is masked, its attributes are kept. */
    public static String setCookieHeader(String value) {
        if (value == null) return null;
        int eq = value.indexOf('=');
        if (eq < 0) return MASK;
        int end = value.indexOf(';', eq);
        return value.substring(0, eq + 1) + MASK + (end < 0 ? "" : value.substring(end));
    }

    /** A header value, masked according to what the header carries. */
    public static String header(String name, String value) {
        String lower = name.toLowerCase(Locale.ROOT);
        return switch (lower) {
            case "cookie" -> cookieHeader(value);
            case "set-cookie" -> setCookieHeader(value);
            case "authorization", "proxy-authorization" -> credentials(value);
            default -> value(name, value);
        };
    }

    /** Body text of the given media type ("application/json", form, XML...). */
    public static String body(String body, String mediaType) {
        if (body == null) return null;
        String type = mediaType == null ? "" : mediaType.toLowerCase(Locale.ROOT);
        if (type.contains("x-www-form-urlencoded")) return form(body);
        String redacted = json(body);
        return type.contains("xml") ? xml(redacted) : redacted;
    }

    static String json(String body) {
        Matcher m = JSON_FIELD.matcher(body);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String replacement = isSensitiveName(m.group(2))
                    ? m.group(1) + "\"" + MASK + "\""
                    : m.group();
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }

    static String form(String body) {
        StringBuilder out = new StringBuilder();
        for (String pair : body.split("&", -1)) {
            if (!out.isEmpty()) out.append('&');
            int eq = pair.indexOf('=');
            String rawName = eq < 0 ? pair : pair.substring(0, eq);
            if (eq >= 0 && isSensitiveName(decode(rawName))) {
                out.append(rawName).append('=').append(MASK);
            } else {
                out.append(pair);
            }
        }
        return out.toString();
    }

    static String xml(String body) {
        Matcher m = XML_ELEMENT.matcher(body);
        StringBuilder out = new StringBuilder();
        while (m.find()) {
            String replacement = isSensitiveName(localName(m.group(2)))
                    ? m.group(1) + MASK + m.group(4)
                    : m.group();
            m.appendReplacement(out, Matcher.quoteReplacement(replacement));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String localName(String tag) {
        int colon = tag.indexOf(':');
        return colon < 0 ? tag : tag.substring(colon + 1);
    }

    private static String decode(String s) {
        try {
            return URLDecoder.decode(s, StandardCharsets.UTF_8);
        } catch (IllegalArgumentException e) {
            return s;
        }
    }
}
