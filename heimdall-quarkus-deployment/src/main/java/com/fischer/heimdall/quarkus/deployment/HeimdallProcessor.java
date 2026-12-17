package com.fischer.heimdall.quarkus.deployment;

import com.fischer.heimdall.beans.BeansService;
import com.fischer.heimdall.endpoints.RouteTemplates;
import com.fischer.heimdall.quarkus.HeimdallRecorder;
import com.fischer.heimdall.tracing.ClassMatcher;
import io.quarkus.arc.deployment.AnnotationsTransformerBuildItem;
import io.quarkus.arc.deployment.ValidationPhaseBuildItem;
import io.quarkus.arc.processor.AnnotationsTransformer;
import io.quarkus.arc.processor.BeanInfo;
import io.quarkus.arc.processor.InjectionPointInfo;
import io.quarkus.deployment.IsDevelopment;
import io.quarkus.deployment.annotations.BuildProducer;
import io.quarkus.deployment.annotations.BuildStep;
import io.quarkus.deployment.annotations.ExecutionTime;
import io.quarkus.deployment.annotations.Record;
import io.quarkus.deployment.builditem.CombinedIndexBuildItem;
import io.quarkus.deployment.builditem.FeatureBuildItem;
import io.quarkus.deployment.builditem.nativeimage.NativeImageResourceBuildItem;
import io.quarkus.deployment.builditem.nativeimage.ReflectiveClassBuildItem;
import io.quarkus.devui.spi.page.CardPageBuildItem;
import io.quarkus.devui.spi.page.Page;
import io.quarkus.vertx.http.deployment.HttpRootPathBuildItem;
import org.eclipse.microprofile.config.ConfigProvider;
import org.jboss.jandex.AnnotationInstance;
import org.jboss.jandex.AnnotationTarget;
import org.jboss.jandex.ClassInfo;
import org.jboss.jandex.DotName;
import org.jboss.jandex.IndexView;
import org.jboss.jandex.MethodInfo;
import org.jboss.jandex.Type;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;

/**
 * The heimdall-quarkus extension's build steps. What heimdall-core works out by
 * reflection at runtime is worked out here once, from the build's index and Arc's own
 * bean resolution, and recorded; heimdall-core keeps its runtime path as a fallback.
 */
class HeimdallProcessor {

    static final String FEATURE = "heimdall";
    static final String HEIMDALL_PACKAGE = "com.fischer.heimdall.";
    static final DotName PATH = DotName.createSimple("jakarta.ws.rs.Path");
    static final DotName MONITOR = DotName.createSimple("com.fischer.heimdall.tracing.HeimdallMonitor");
    static final Set<DotName> HTTP_METHODS = Set.of(
            DotName.createSimple("jakarta.ws.rs.GET"), DotName.createSimple("jakarta.ws.rs.POST"),
            DotName.createSimple("jakarta.ws.rs.PUT"), DotName.createSimple("jakarta.ws.rs.DELETE"),
            DotName.createSimple("jakarta.ws.rs.PATCH"), DotName.createSimple("jakarta.ws.rs.HEAD"),
            DotName.createSimple("jakarta.ws.rs.OPTIONS"));

    @BuildStep
    FeatureBuildItem feature() {
        return new FeatureBuildItem(FEATURE);
    }

    /** Route templates of every resource method: /orders/{id} for OrderResource#get(long). */
    @BuildStep
    @Record(ExecutionTime.STATIC_INIT)
    RouteTemplatesBuildItem routeTemplates(CombinedIndexBuildItem combined, HeimdallRecorder recorder) {
        Map<String, String> templates = templates(combined.getIndex());
        recorder.routeTemplates(templates);
        return new RouteTemplatesBuildItem(templates);
    }

    static Map<String, String> templates(IndexView index) {
        Map<String, String> templates = new LinkedHashMap<>();
        Set<ClassInfo> resources = new HashSet<>();
        for (AnnotationInstance path : index.getAnnotations(PATH)) {
            AnnotationTarget target = path.target();
            if (target.kind() == AnnotationTarget.Kind.CLASS) resources.add(target.asClass());
            else if (target.kind() == AnnotationTarget.Kind.METHOD) resources.add(target.asMethod().declaringClass());
        }
        for (ClassInfo resource : resources) {
            if (Modifier.isInterface(resource.flags())) {
                // the resource is whatever implements it: same template, the implementor's name
                for (ClassInfo impl : index.getAllKnownImplementors(resource.name())) {
                    addMethods(templates, impl.name().toString(), resource, classPath(resource));
                }
            } else {
                String classPath = classPath(resource);
                if (classPath == null) {
                    for (DotName iface : resource.interfaceNames()) {
                        ClassInfo i = index.getClassByName(iface);
                        if (i != null && classPath(i) != null) {
                            classPath = classPath(i);
                            break;
                        }
                    }
                }
                addMethods(templates, resource.name().toString(), resource, classPath);
            }
        }
        return templates;
    }

    private static void addMethods(Map<String, String> templates, String className, ClassInfo declaring, String classPath) {
        for (MethodInfo method : declaring.methods()) {
            boolean endpoint = method.annotations().stream()
                    .anyMatch(a -> a.target().kind() == AnnotationTarget.Kind.METHOD
                            && (HTTP_METHODS.contains(a.name()) || a.name().equals(PATH)));
            if (!endpoint) continue;
            AnnotationInstance methodPath = method.annotation(PATH);
            String template = RouteTemplates.join(classPath, methodPath == null ? null : methodPath.value().asString());
            String[] params = method.parameterTypes().stream().map(HeimdallProcessor::typeName).toArray(String[]::new);
            templates.put(RouteTemplates.key(className, method.name(), params), template);
        }
    }

    private static String classPath(ClassInfo type) {
        AnnotationInstance path = type.declaredAnnotation(PATH);
        return path == null ? null : path.value().asString();
    }

    /** As Class.getTypeName gives it: long, java.lang.String, java.lang.String[], java.util.List. */
    static String typeName(Type type) {
        return switch (type.kind()) {
            case ARRAY -> typeName(type.asArrayType().constituent()) + "[]".repeat(type.asArrayType().dimensions());
            case PRIMITIVE -> type.asPrimitiveType().primitive().name().toLowerCase();
            case TYPE_VARIABLE -> type.asTypeVariable().bounds().isEmpty()
                    ? "java.lang.Object" : typeName(type.asTypeVariable().bounds().get(0));
            default -> type.name().toString();
        };
    }

    /** The CDI bean graph from Arc's own resolution, the same nodes the runtime path shows. */
    @BuildStep
    @Record(ExecutionTime.STATIC_INIT)
    BeanGraphBuildItem beanGraph(ValidationPhaseBuildItem validation, HeimdallRecorder recorder) {
        Map<String, List<String>> nodes = new LinkedHashMap<>();
        Set<List<String>> edges = new java.util.LinkedHashSet<>();
        validation.getContext().beans().forEach(bean -> {
            String id = beanClass(bean);
            // synthetic beans are the frameworks' (a datasource, Hibernate's session)
            if (id == null || bean.isSynthetic() || BeansService.isNoise(id)) return;
            nodes.computeIfAbsent(id, k -> node(bean, id));
            for (InjectionPointInfo ip : bean.getAllInjectionPoints()) {
                BeanInfo target = ip.getResolvedBean();
                String to = target == null || target.isSynthetic() ? null : beanClass(target);
                if (to != null && !BeansService.isNoise(to)) edges.add(List.of(id, to));
            }
        });
        List<List<String>> edgeList = new ArrayList<>(edges);
        recorder.beanGraph(new ArrayList<>(nodes.values()), edgeList);
        return new BeanGraphBuildItem(nodes.size(), edgeList.size());
    }

    private static String beanClass(BeanInfo bean) {
        return bean.getBeanClass() == null ? null : bean.getBeanClass().toString();
    }

    private static List<String> node(BeanInfo bean, String id) {
        List<String> node = new ArrayList<>();
        node.add(id);
        // generated classes (a REST client's ShippingClient$$CDIWrapper) by their own name
        String simple = id.substring(id.lastIndexOf('.') + 1);
        int generated = simple.indexOf("$$");
        node.add((generated > 0 ? simple.substring(0, generated) : simple).replace('$', '.'));
        node.add(bean.getScope().getDotName().withoutPackagePrefix());
        bean.getTypes().stream()
                .map(Type::toString)
                .filter(t -> !t.equals("java.lang.Object"))
                .forEach(node::add);
        return node;
    }

    /**
     * heimdall.tracing.include (class globs, @annotations) binds Heimdall's interceptor to
     * the matching classes even without @HeimdallMonitor. Read at build time: changing it
     * later only narrows what is traced among the classes bound here.
     */
    @BuildStep
    AnnotationsTransformerBuildItem include() {
        List<String> entries = ConfigProvider.getConfig()
                .getOptionalValues("heimdall.tracing.include", String.class).orElse(List.of());
        Predicate<ClassInfo> matches = includeMatcher(entries);
        return new AnnotationsTransformerBuildItem(AnnotationsTransformer.appliedToClass()
                .whenClass(c -> includable(c) && matches.test(c))
                .thenTransform(t -> t.add(MONITOR)));
    }

    static Predicate<ClassInfo> includeMatcher(List<String> entries) {
        List<Pattern> globs = new ArrayList<>();
        List<DotName> annotations = new ArrayList<>();
        for (String raw : entries) {
            String entry = raw.trim();
            if (entry.isEmpty()) continue;
            if (entry.startsWith("@")) annotations.add(DotName.createSimple(entry.substring(1)));
            else globs.add(ClassMatcher.glob(entry));
        }
        if (globs.isEmpty() && annotations.isEmpty()) return c -> false;
        return c -> {
            String name = c.name().toString();
            for (Pattern glob : globs) if (glob.matcher(name).matches()) return true;
            for (DotName annotation : annotations) if (c.hasDeclaredAnnotation(annotation)) return true;
            return false;
        };
    }

    /** A class Arc can intercept, of the application rather than Heimdall's own. */
    static boolean includable(ClassInfo c) {
        int flags = c.flags();
        return !c.name().toString().startsWith(HEIMDALL_PACKAGE)
                && !Modifier.isInterface(flags) && !Modifier.isAbstract(flags) && !Modifier.isFinal(flags)
                && c.nestingType() != ClassInfo.NestingType.ANONYMOUS
                && !c.isRecord() && !c.isEnum()
                && !c.hasDeclaredAnnotation(MONITOR);
    }

    /** A native image only reflects on what it is told about: Heimdall's own classes (JSON views, records). */
    @BuildStep
    void nativeImage(CombinedIndexBuildItem combined,
                     BuildProducer<ReflectiveClassBuildItem> reflective,
                     BuildProducer<NativeImageResourceBuildItem> resources) {
        String[] classes = combined.getIndex().getKnownClasses().stream()
                .map(c -> c.name().toString())
                .filter(n -> n.startsWith(HEIMDALL_PACKAGE))
                .toArray(String[]::new);
        reflective.produce(ReflectiveClassBuildItem.builder(classes).constructors().methods().fields().build());
        resources.produce(new NativeImageResourceBuildItem("META-INF/heimdall/version.properties"));
    }

    /** The Dev UI card: the dashboard, and a few numbers from this build. */
    @BuildStep(onlyIf = IsDevelopment.class)
    CardPageBuildItem devUi(HttpRootPathBuildItem root, RouteTemplatesBuildItem routes, BeanGraphBuildItem beans) {
        CardPageBuildItem card = new CardPageBuildItem();
        // resolvePath drops the trailing slash; the dashboard lives at /heimdall/
        String dashboard = root.resolvePath("heimdall") + "/";
        card.addPage(Page.externalPageBuilder("Dashboard")
                .icon("font-awesome-solid:eye")
                .url(dashboard, dashboard)
                .doNotEmbed());
        // an external page shows a link icon where the label would be: the counts go in the title
        card.addPage(Page.externalPageBuilder("Endpoints: " + routes.count())
                .icon("font-awesome-solid:route")
                .url(dashboard + "#/endpoints", dashboard + "#/endpoints")
                .doNotEmbed());
        card.addPage(Page.externalPageBuilder("Beans: " + beans.nodes())
                .icon("font-awesome-solid:diagram-project")
                .url(dashboard + "#/beans", dashboard + "#/beans")
                .doNotEmbed());
        return card;
    }
}
