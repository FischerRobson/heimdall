package com.fischer.heimdall.kubernetes;

import com.fischer.heimdall.hub.HubInstance;
import com.fischer.heimdall.hub.InstanceProvider;
import io.fabric8.kubernetes.api.model.Container;
import io.fabric8.kubernetes.api.model.ContainerStatus;
import io.fabric8.kubernetes.api.model.Event;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.Probe;
import io.fabric8.kubernetes.api.model.Quantity;
import io.fabric8.kubernetes.client.KubernetesClient;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import org.jboss.logging.Logger;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The pods Heimdall watches, and the other instances for the hub. */
@ApplicationScoped
public class KubernetesService implements InstanceProvider {

    private static final Logger LOG = Logger.getLogger(KubernetesService.class);
    static final long CACHE_MS = 10_000;
    static final int EVENTS_PER_POD = 10;

    @Inject
    KubernetesClient client;

    @Inject
    KubernetesSettings settings;

    private volatile List<Pod> cachedPods = List.of();
    private volatile long cachedAt;

    String namespace() {
        return settings.namespace().orElseGet(() -> {
            String ns = client.getNamespace();
            return ns == null ? "default" : ns;
        });
    }

    /** Pods by the selector, or just this one; cached briefly so the hub doesn't hammer the API. */
    synchronized List<Pod> pods() {
        long now = System.currentTimeMillis();
        if (now - cachedAt < CACHE_MS) return cachedPods;
        String ns = namespace();
        List<Pod> pods;
        if (settings.selector().isPresent()) {
            pods = client.pods().inNamespace(ns).withLabelSelector(settings.selector().get()).list().getItems();
        } else if (settings.self() != null) {
            Pod self = client.pods().inNamespace(ns).withName(settings.self()).get();
            pods = self == null ? List.of() : List.of(self);
        } else {
            pods = List.of();
        }
        cachedPods = pods.stream().sorted(Comparator.comparing(p -> p.getMetadata().getName())).toList();
        cachedAt = now;
        return cachedPods;
    }

    @Override
    public List<HubInstance> instances() {
        if (settings.selector().isEmpty()) return List.of();
        List<HubInstance> instances = new ArrayList<>();
        try {
            for (Pod pod : pods()) {
                String ip = pod.getStatus() == null ? null : pod.getStatus().getPodIP();
                if (ip == null || !"Running".equals(pod.getStatus().getPhase())) continue;
                String host = ip.contains(":") ? "[" + ip + "]" : ip;
                Map<String, String> labels = new LinkedHashMap<>();
                labels.put("namespace", pod.getMetadata().getNamespace());
                if (pod.getSpec() != null && pod.getSpec().getNodeName() != null) labels.put("node", pod.getSpec().getNodeName());
                instances.add(new HubInstance(pod.getMetadata().getName(),
                        settings.scheme() + "://" + host + ":" + settings.port(),
                        settings.token().orElse(null), "kubernetes", labels));
            }
        } catch (RuntimeException e) {
            LOG.debugv("could not list pods: {0}", e.getMessage());
        }
        return instances;
    }

    public List<PodView> podViews() {
        List<Pod> pods = pods();
        List<Event> events = pods.isEmpty() ? List.of() : events();
        return pods.stream().map(p -> view(p, events)).toList();
    }

    private List<Event> events() {
        try {
            return client.v1().events().inNamespace(namespace()).list().getItems();
        } catch (RuntimeException e) {
            // no right to read events: the pods are still worth showing
            LOG.debugv("could not list events: {0}", e.getMessage());
            return List.of();
        }
    }

    private PodView view(Pod pod, List<Event> events) {
        String name = pod.getMetadata().getName();
        Map<String, ContainerStatus> statuses = new LinkedHashMap<>();
        if (pod.getStatus() != null && pod.getStatus().getContainerStatuses() != null) {
            for (ContainerStatus s : pod.getStatus().getContainerStatuses()) statuses.put(s.getName(), s);
        }
        List<PodView.ContainerView> containers = new ArrayList<>();
        int restarts = 0;
        for (Container c : pod.getSpec() == null ? List.<Container>of() : pod.getSpec().getContainers()) {
            ContainerStatus s = statuses.get(c.getName());
            int r = s == null || s.getRestartCount() == null ? 0 : s.getRestartCount();
            restarts += r;
            containers.add(new PodView.ContainerView(c.getName(), c.getImage(),
                    s != null && Boolean.TRUE.equals(s.getReady()), r, state(s), lastTermination(s),
                    quantities(c.getResources() == null ? null : c.getResources().getRequests()),
                    quantities(c.getResources() == null ? null : c.getResources().getLimits()),
                    probes(c)));
        }
        List<PodView.EventView> podEvents = events.stream()
                .filter(e -> e.getInvolvedObject() != null && name.equals(e.getInvolvedObject().getName()))
                .sorted(Comparator.comparing(KubernetesService::lastSeen, Comparator.nullsFirst(Comparator.naturalOrder())).reversed())
                .limit(EVENTS_PER_POD)
                .map(e -> new PodView.EventView(e.getType(), e.getReason(), e.getMessage(), e.getCount(), lastSeen(e)))
                .toList();
        return new PodView(name, pod.getMetadata().getNamespace(),
                pod.getStatus() == null ? null : pod.getStatus().getPhase(),
                pod.getSpec() == null ? null : pod.getSpec().getNodeName(),
                pod.getStatus() == null ? null : pod.getStatus().getPodIP(),
                pod.getStatus() == null ? null : pod.getStatus().getStartTime(),
                name.equals(settings.self()), restarts,
                pod.getMetadata().getLabels() == null ? Map.of() : pod.getMetadata().getLabels(),
                containers, podEvents);
    }

    private static String lastSeen(Event e) {
        if (e.getLastTimestamp() != null) return e.getLastTimestamp();
        if (e.getEventTime() != null) return e.getEventTime().getTime();
        return e.getMetadata() == null ? null : e.getMetadata().getCreationTimestamp();
    }

    private static String state(ContainerStatus s) {
        if (s == null || s.getState() == null) return "unknown";
        if (s.getState().getRunning() != null) return "running";
        if (s.getState().getWaiting() != null) return "waiting: " + s.getState().getWaiting().getReason();
        if (s.getState().getTerminated() != null) return "terminated: " + s.getState().getTerminated().getReason();
        return "unknown";
    }

    private static String lastTermination(ContainerStatus s) {
        if (s == null || s.getLastState() == null || s.getLastState().getTerminated() == null) return null;
        var t = s.getLastState().getTerminated();
        return t.getReason() + " (exit " + t.getExitCode() + (t.getFinishedAt() == null ? "" : ", " + t.getFinishedAt()) + ")";
    }

    private static Map<String, String> quantities(Map<String, Quantity> q) {
        Map<String, String> view = new LinkedHashMap<>();
        if (q != null) q.forEach((k, v) -> view.put(k, v.toString()));
        return view;
    }

    private static Map<String, String> probes(Container c) {
        Map<String, String> view = new LinkedHashMap<>();
        probe(view, "liveness", c.getLivenessProbe());
        probe(view, "readiness", c.getReadinessProbe());
        probe(view, "startup", c.getStartupProbe());
        return view;
    }

    private static void probe(Map<String, String> view, String kind, Probe p) {
        if (p == null) return;
        String how;
        if (p.getHttpGet() != null) how = "GET " + p.getHttpGet().getPath() + " :" + p.getHttpGet().getPort().getValue();
        else if (p.getTcpSocket() != null) how = "tcp :" + p.getTcpSocket().getPort().getValue();
        else if (p.getExec() != null) how = "exec " + String.join(" ", p.getExec().getCommand());
        else if (p.getGrpc() != null) how = "grpc :" + p.getGrpc().getPort();
        else how = "?";
        view.put(kind, how + " every " + (p.getPeriodSeconds() == null ? 10 : p.getPeriodSeconds()) + "s, fails after "
                + (p.getFailureThreshold() == null ? 3 : p.getFailureThreshold()));
    }
}
