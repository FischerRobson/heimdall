package com.fischer.heimdall.endpoints;

import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.Path;
import org.jboss.resteasy.reactive.server.SimpleResourceInfo;

import java.lang.reflect.AnnotatedElement;
import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The route template of a matched resource method — {@code /orders/{id}}, not
 * {@code /orders/42} — so all calls of an endpoint add up in one row. Built from the
 * class and method {@code @Path} annotations once per method, then cached.
 */
@ApplicationScoped
public class RouteTemplates {

    private final Map<String, String> cache = new ConcurrentHashMap<>();

    // worked out at build time by the heimdall-quarkus extension: no reflection at runtime
    private static volatile Map<String, String> preset = Map.of();

    /** Templates by {@link #key(String, String, String[])}, from the extension's build step. */
    public static void preset(Map<String, String> templates) {
        preset = Map.copyOf(templates);
    }

    /** How many templates the build gave (0 without the extension). */
    public static int presetSize() {
        return preset.size();
    }

    /** "com.acme.Orders#get(long,java.lang.String)": parameter types as Class.getTypeName gives them. */
    public static String key(String className, String methodName, String[] parameterTypes) {
        return className + '#' + methodName + '(' + String.join(",", parameterTypes) + ')';
    }

    /** The template, or null when the resource method can't be resolved. */
    public String of(SimpleResourceInfo info) {
        if (info == null || info.getResourceClass() == null || info.getMethodName() == null) return null;
        String key = key(info.getResourceClass().getName(), info.getMethodName(),
                Arrays.stream(info.parameterTypes()).map(Class::getTypeName).toArray(String[]::new));
        String known = preset.get(key);
        if (known != null) return known;
        String template = cache.computeIfAbsent(key, k -> resolve(info));
        return template.isEmpty() ? null : template;
    }

    private static String resolve(SimpleResourceInfo info) {
        Class<?> type = info.getResourceClass();
        Method method = findMethod(type, info.getMethodName(), info.parameterTypes());
        if (method == null) return "";
        String classPath = pathOf(type);
        if (classPath == null) {
            // the @Path may sit on an interface the resource implements
            for (Class<?> iface : type.getInterfaces()) {
                classPath = pathOf(iface);
                if (classPath != null) break;
            }
        }
        return join(classPath, pathOf(method));
    }

    private static Method findMethod(Class<?> type, String name, Class<?>[] params) {
        for (Class<?> c = type; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                return c.getDeclaredMethod(name, params);
            } catch (NoSuchMethodException ignored) {
                // keep looking up the hierarchy
            }
        }
        return null;
    }

    private static String pathOf(AnnotatedElement element) {
        Path path = element.getAnnotation(Path.class);
        return path == null ? null : path.value();
    }

    /** "/orders" + "{id: \\d+}" -> "/orders/{id}" */
    public static String join(String classPath, String methodPath) {
        StringBuilder out = new StringBuilder();
        for (String part : new String[]{classPath, methodPath}) {
            if (part == null || part.isBlank()) continue;
            String trimmed = part.strip().replaceAll("^/+|/+$", "");
            if (!trimmed.isEmpty()) out.append('/').append(trimmed);
        }
        String template = out.isEmpty() ? "/" : out.toString();
        // drop regular expressions from parameters: {id: \d+} -> {id}
        return template.replaceAll("\\{\\s*([^}:\\s]+)\\s*:[^}]*}", "{$1}");
    }
}
