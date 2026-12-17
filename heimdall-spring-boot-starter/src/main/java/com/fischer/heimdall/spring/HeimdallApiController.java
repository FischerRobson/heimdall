package com.fischer.heimdall.spring;

import com.fischer.heimdall.beans.BeanEdge;
import com.fischer.heimdall.beans.BeanGraph;
import com.fischer.heimdall.beans.BeanNode;
import com.fischer.heimdall.config.Feature;
import com.fischer.heimdall.health.HeimdallVersion;
import com.fischer.heimdall.threads.ThreadDump;
import com.fischer.heimdall.threads.ThreadDumpSummary;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The dashboard's API on Spring MVC: the same paths and JSON as the Quarkus resources. */
@RestController
@RequestMapping("/heimdall/api")
public class HeimdallApiController {

    /** Pages the Spring starter has no data for: the dashboard hides them (page.X=false). */
    static final List<String> UNSUPPORTED_PAGES = List.of("conns", "runtime", "metrics", "errors", "alerts", "docker", "database");

    private final HeimdallState state;
    private final HeimdallGuardFilter guard;
    private final HeimdallProperties properties;
    private final ConfigurableListableBeanFactory beans;
    private final List<String> packages;

    HeimdallApiController(HeimdallState state, HeimdallGuardFilter guard, HeimdallProperties properties,
                          ConfigurableListableBeanFactory beans, List<String> packages) {
        this.state = state;
        this.guard = guard;
        this.properties = properties;
        this.beans = beans;
        this.packages = packages.stream().map(p -> p.endsWith(".") ? p : p + ".").toList();
    }

    // --- auth -----------------------------------------------------------------------------

    public record LoginRequest(String token) {}

    @GetMapping("/auth/status")
    public Map<String, Object> authStatus(HttpServletRequest request) {
        Map<String, Object> status = new LinkedHashMap<>();
        if (!guard.required()) {
            status.put("required", false);
            status.put("authenticated", true);
            status.put("role", "admin");
            return status;
        }
        String role = guard.role(request);
        status.put("required", true);
        status.put("mode", "token");
        status.put("authenticated", role != null);
        status.put("role", role);
        return status;
    }

    @PostMapping("/auth/login")
    public ResponseEntity<?> login(@RequestBody(required = false) LoginRequest login, HttpServletRequest request,
                                   HttpServletResponse response) {
        if (!guard.required()) return ResponseEntity.noContent().build();
        String role = login == null ? null : guard.roleForToken(login.token());
        if (role == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "wrong token"));
        }
        response.addCookie(cookie(guard.newSession(role), request, (int) HeimdallGuardFilter.TTL.toSeconds()));
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/auth/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request, HttpServletResponse response) {
        guard.revoke(HeimdallGuardFilter.cookie(request));
        response.addCookie(cookie("", request, 0));
        return ResponseEntity.noContent().build();
    }

    private static Cookie cookie(String value, HttpServletRequest request, int maxAge) {
        Cookie cookie = new Cookie(HeimdallGuardFilter.COOKIE, value);
        cookie.setPath(request.getContextPath() + "/heimdall");
        cookie.setHttpOnly(true);
        cookie.setSecure(request.isSecure());
        cookie.setAttribute("SameSite", "Strict");
        cookie.setMaxAge(maxAge);
        return cookie;
    }

    // --- features, health -------------------------------------------------------------------

    @GetMapping("/features")
    public Map<String, Boolean> features(HttpServletRequest request) {
        boolean admin = "admin".equals(request.getAttribute(HeimdallGuardFilter.ROLE_ATTRIBUTE)) || !guard.required();
        Map<String, Boolean> features = new LinkedHashMap<>();
        // what the Spring starter does not implement (yet) is off, whatever the configuration says
        for (Feature feature : Feature.values()) features.put(feature.key(), false);
        features.put(Feature.CAPTURE_BODIES.key(), false);
        features.put("admin", admin);
        features.put("agent", true);
        for (String page : UNSUPPORTED_PAGES) features.put("page." + page, false);
        return features;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "snapshots", state.history.getAll().size(), "version", HeimdallVersion.get());
    }

    // --- metrics, history -----------------------------------------------------------------

    @GetMapping("/metrics")
    public Object metrics() {
        return state.metrics.getMetrics();
    }

    @GetMapping("/metrics/history")
    public Object metricsHistory(@RequestParam(defaultValue = "3m") String range) {
        return range.equals("1h") ? state.history.getPerMinute() : state.history.getAll();
    }

    // --- traces ---------------------------------------------------------------------------

    @GetMapping("/traces")
    public Object traces() {
        return state.traces.getAll();
    }

    @GetMapping("/traces/errors")
    public Object traceErrors() {
        return state.traces.getErrors();
    }

    @GetMapping("/traces/method/{method}")
    public Object tracesByMethod(@PathVariable String method) {
        return state.traces.getByMethod(method);
    }

    @GetMapping("/traces/settings")
    public Map<String, Object> traceSettings() {
        Map<String, Object> view = new LinkedHashMap<>();
        view.put("sampleRate", 1.0);
        view.put("otelLink", null);
        view.put("openTelemetry", false);
        view.put("bytes", state.traces.bytes());
        return view;
    }

    // --- endpoints, methods ---------------------------------------------------------------

    @GetMapping("/endpoints/stats")
    public Map<String, Object> endpointStats() {
        return Map.of("endpoints", state.endpoints.snapshot());
    }

    @DeleteMapping("/endpoints/stats")
    public ResponseEntity<Void> resetEndpoints() {
        state.endpoints.reset();
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/beans/stats")
    public Map<String, Object> beanStats() {
        return Map.of("slowThresholdMs", state.methods.getSlowThresholdMs(), "beans", state.methods.snapshot());
    }

    @DeleteMapping("/beans/stats")
    public ResponseEntity<Void> resetBeanStats() {
        state.methods.reset();
        return ResponseEntity.noContent().build();
    }

    // --- bean graph, from the ApplicationContext --------------------------------------------

    @GetMapping("/beans/graph")
    public BeanGraph beanGraph() {
        Map<String, BeanNode> nodes = new LinkedHashMap<>();
        Map<String, String> idByName = new LinkedHashMap<>();
        for (String name : beans.getBeanDefinitionNames()) {
            BeanDefinition definition = beans.getBeanDefinition(name);
            if (definition.isAbstract()) continue;
            Class<?> type = beans.getType(name, false);
            if (type == null || !watched(type.getName())) continue;
            List<String> types = new ArrayList<>();
            for (Class<?> i : type.getInterfaces()) types.add(i.getName());
            nodes.putIfAbsent(type.getName(), new BeanNode(type.getName(), type.getSimpleName(), type.getName(),
                    definition.isSingleton() ? "singleton" : definition.getScope(), types));
            idByName.put(name, type.getName());
        }
        Set<BeanEdge> edges = new LinkedHashSet<>();
        for (Map.Entry<String, String> bean : idByName.entrySet()) {
            for (String dependency : beans.getDependenciesForBean(bean.getKey())) {
                String to = idByName.get(dependency);
                if (to != null && !to.equals(bean.getValue())) edges.add(new BeanEdge(bean.getValue(), to));
            }
        }
        return new BeanGraph(new ArrayList<>(nodes.values()), edges);
    }

    private boolean watched(String className) {
        for (String p : packages) if (className.startsWith(p)) return true;
        return false;
    }

    // --- threads --------------------------------------------------------------------------

    @PostMapping("/threads/dump")
    public ThreadDump dump() {
        return state.captureDump();
    }

    @GetMapping("/threads/dumps")
    public List<ThreadDumpSummary> dumps() {
        return state.dumps().stream().map(HeimdallApiController::summarize).toList();
    }

    private static ThreadDumpSummary summarize(ThreadDump dump) {
        Map<String, Integer> stateCounts = new java.util.TreeMap<>();
        for (var entry : dump.getThreads()) stateCounts.merge(entry.getState(), 1, Integer::sum);
        return ThreadDumpSummary.builder().id(dump.getId()).timestamp(dump.getTimestamp())
                .threadCount(dump.getThreadCount()).deadlockedThreadCount(dump.getDeadlockedThreadCount())
                .stateCounts(stateCounts).build();
    }

    @GetMapping("/threads/dumps/{id}")
    public ThreadDump dumpById(@PathVariable String id) {
        return state.dump(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND));
    }
}
