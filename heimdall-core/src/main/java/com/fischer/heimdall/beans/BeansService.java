package com.fischer.heimdall.beans;

import com.fischer.heimdall.tracing.HeimdallMonitor;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.AmbiguousResolutionException;
import jakarta.enterprise.inject.Any;
import jakarta.enterprise.inject.Default;
import jakarta.enterprise.inject.spi.Bean;
import jakarta.enterprise.inject.spi.BeanManager;
import jakarta.enterprise.inject.spi.InjectionPoint;
import jakarta.enterprise.util.AnnotationLiteral;
import jakarta.inject.Inject;
import lombok.RequiredArgsConstructor;

import java.lang.annotation.Annotation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.lang.reflect.ParameterizedType;
import java.lang.reflect.Type;
import java.util.*;

@ApplicationScoped
@HeimdallMonitor
@RequiredArgsConstructor
public class BeansService {
    private final BeanManager beanManager;

    private static volatile BeanGraph preset;

    public static void preset(BeanGraph graph) {
        preset = graph;
    }

    public static boolean hasPreset() {
        return preset != null;
    }

    public BeanGraph getGraph() {
        if (preset != null) return preset;
        Set<Bean<?>> allBeans = beanManager.getBeans(Object.class, new AnnotationLiteral<Any>() {});

        Map<String, BeanNode> nodeMap = new LinkedHashMap<>();
        Set<BeanEdge> edges = new LinkedHashSet<>();

        for (Bean<?> bean : allBeans) {
            if (isNoise(bean)) continue;

            String fullClass = bean.getBeanClass().getName();

            if (!nodeMap.containsKey(fullClass)) {
                nodeMap.put(fullClass, new BeanNode(
                        fullClass,
                        bean.getBeanClass().getSimpleName(),
                        fullClass,
                        bean.getScope().getSimpleName(),
                        bean.getTypes().stream()
                                .map(Type::getTypeName)
                                .filter(t -> !t.equals("java.lang.Object"))
                                .toList()
                ));
            }

            for (Dependency dependency : dependenciesOf(bean)) {
                for (Bean<?> target : resolve(dependency)) {
                    if (isNoise(target)) continue;

                    edges.add(new BeanEdge(fullClass, target.getBeanClass().getName()));
                }
            }
        }

        return new BeanGraph(new ArrayList<>(nodeMap.values()), edges);
    }

    record Dependency(Type type, Annotation[] qualifiers) {}

    private List<Dependency> dependenciesOf(Bean<?> bean) {
        List<Dependency> deps = new ArrayList<>();

        for (InjectionPoint ip : bean.getInjectionPoints()) {
            deps.add(new Dependency(ip.getType(), ip.getQualifiers().toArray(Annotation[]::new)));
        }
        if (!deps.isEmpty()) return deps;

        Class<?> beanClass = bean.getBeanClass();

        for (Field field : beanClass.getDeclaredFields()) {
            if (field.isAnnotationPresent(Inject.class)) {
                deps.add(new Dependency(field.getGenericType(), qualifiers(field.getAnnotations())));
            }
        }
        if (!deps.isEmpty()) return deps;

        List<Field> finalFields = Arrays.stream(beanClass.getDeclaredFields())
                .filter(f -> Modifier.isFinal(f.getModifiers()))
                .filter(f -> !Modifier.isStatic(f.getModifiers()))
                .toList();

        if (!finalFields.isEmpty()) {
            Class<?>[] finalTypes = finalFields.stream().map(Field::getType).toArray(Class[]::new);
            boolean hasMatchingConstructor = Arrays.stream(beanClass.getDeclaredConstructors())
                    .anyMatch(c -> Arrays.equals(c.getParameterTypes(), finalTypes));

            if (hasMatchingConstructor) {
                finalFields.forEach(f -> deps.add(new Dependency(f.getGenericType(), qualifiers(f.getAnnotations()))));
            }
        }

        for (Constructor<?> constructor : beanClass.getDeclaredConstructors()) {
            if (constructor.isAnnotationPresent(Inject.class)) {
                Type[] types = constructor.getGenericParameterTypes();
                Annotation[][] annotations = constructor.getParameterAnnotations();
                for (int i = 0; i < types.length; i++) {
                    deps.add(new Dependency(types[i],
                            qualifiers(i < annotations.length ? annotations[i] : new Annotation[0])));
                }
            }
        }

        return deps;
    }

    private Set<Bean<?>> resolve(Dependency dependency) {
        Type type = dependency.type();
        Annotation[] qualifiers = withoutDefault(dependency.qualifiers());

        if (type instanceof ParameterizedType p && p.getRawType() instanceof Class<?> raw) {
            if (LAZY_HANDLES.contains(raw.getName())) {
                return beans(p.getActualTypeArguments()[0], qualifiers);
            }
            if (EVENT.equals(raw.getName())) {
                return Set.of();
            }
        }

        Set<Bean<?>> candidates = beans(type, dependency.qualifiers());
        if (candidates.size() <= 1) return candidates;
        try {
            Bean<?> resolved = beanManager.resolve(candidates);
            return resolved != null ? Set.of(resolved) : candidates;
        } catch (AmbiguousResolutionException e) {
            return candidates;
        }
    }

    private Set<Bean<?>> beans(Type type, Annotation[] qualifiers) {
        try {
            return beanManager.getBeans(type, qualifiers);
        } catch (RuntimeException e) {
            return Set.of();
        }
    }

    private static final Set<String> LAZY_HANDLES = Set.of(
            "jakarta.enterprise.inject.Instance",
            "jakarta.inject.Provider",
            "io.quarkus.arc.InjectableInstance");
    private static final String EVENT = "jakarta.enterprise.event.Event";

    private Annotation[] qualifiers(Annotation[] annotations) {
        return Arrays.stream(annotations)
                .filter(a -> beanManager.isQualifier(a.annotationType()))
                .toArray(Annotation[]::new);
    }

    private static Annotation[] withoutDefault(Annotation[] qualifiers) {
        return Arrays.stream(qualifiers)
                .filter(a -> !a.annotationType().equals(Default.class))
                .toArray(Annotation[]::new);
    }

    private boolean isNoise(Bean<?> bean) {
        return isNoise(bean.getBeanClass().getName());
    }

    public static boolean isNoise(String name) {
        return name.startsWith("io.quarkus")
                || name.startsWith("jakarta")
                || name.startsWith("org.jboss")
                || name.startsWith("io.smallrye")
                || name.startsWith("io.vertx")
                || name.startsWith("com.sun")
                || name.startsWith("org.apache.camel")
                || name.startsWith("io.netty")
                || name.startsWith("java.")

                || name.startsWith("com.fischer.heimdall.");
    }
}