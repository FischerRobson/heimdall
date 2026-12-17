package com.fischer.heimdall.standalone;

import com.fischer.heimdall.jvm.JvmSource;
import com.fischer.heimdall.metrics.GcEventListener;
import com.sun.tools.attach.VirtualMachine;
import com.sun.tools.attach.VirtualMachineDescriptor;
import io.quarkus.runtime.StartupEvent;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import jakarta.inject.Inject;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

import javax.management.MBeanServerConnection;
import javax.management.remote.JMXConnector;
import javax.management.remote.JMXConnectorFactory;
import javax.management.remote.JMXServiceURL;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.lang.management.PlatformManagedObject;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The JVM named by heimdall.standalone.target, over JMX:
 * <ul>
 *   <li>a pid ({@code 12345} or {@code pid:12345}): a JVM on this machine, run by the same
 *       user, reached through the Attach API (its local management agent is started if
 *       it isn't yet; nothing needs to be set on the target);</li>
 *   <li>{@code host:port}: a JVM started with {@code -Dcom.sun.management.jmxremote.port};</li>
 *   <li>a full {@code service:jmx:...} URL.</li>
 * </ul>
 * Credentials, when the target asks for them: heimdall.standalone.username / .password.
 * A lost connection is retried every few seconds; MXBean proxies are rebuilt then.
 */
@ApplicationScoped
public class RemoteJvmSource implements JvmSource {

    private static final Logger LOG = Logger.getLogger(RemoteJvmSource.class);

    // optional: without it the dashboard starts with the list of local JVMs to pick from
    @ConfigProperty(name = "heimdall.standalone.target")
    Optional<String> configuredTarget;

    private volatile String target;

    @ConfigProperty(name = "heimdall.standalone.username")
    Optional<String> username;

    @ConfigProperty(name = "heimdall.standalone.password")
    Optional<String> password;

    @Inject
    GcEventListener gcEvents;

    private volatile JMXConnector connector;
    private volatile MBeanServerConnection connection;
    private volatile String displayName;
    private final Map<Class<?>, Object> proxies = new ConcurrentHashMap<>();
    private final Map<Class<?>, List<?>> proxyLists = new ConcurrentHashMap<>();

    void onStart(@Observes StartupEvent event) {
        target = configuredTarget.map(String::trim).filter(t -> !t.isEmpty()).orElse(null);
        if (target == null) {
            LOG.info("Heimdall standalone: no heimdall.standalone.target; pick a JVM on the dashboard");
            return;
        }
        try {
            connection();
            LOG.infov("Heimdall standalone: watching {0}", name());
        } catch (IOException e) {
            LOG.warnv("Heimdall standalone: {0} can't be reached yet ({1}); retrying", target, e.getMessage());
        }
    }

    @Override
    public boolean local() {
        return false;
    }

    @Override
    public String name() {
        if (target == null) return "no JVM chosen";
        return displayName != null ? displayName : target;
    }

    public String target() {
        return target;
    }

    /**
     * Switches to a JVM on this machine, by pid. Only local pids: a host or JMX URL chosen
     * through the API would let a caller make this process connect anywhere (and a JMX
     * client deserializes what the server sends), so those come from configuration only.
     */
    public synchronized void select(String pid) throws IOException {
        String p = pid == null ? "" : pid.trim();
        boolean local = VirtualMachine.list().stream().anyMatch(vm -> vm.id().equals(p));
        if (!local || String.valueOf(ProcessHandle.current().pid()).equals(p)) {
            throw new IllegalArgumentException("not a JVM on this machine: " + pid);
        }
        gcEvents.stop();
        drop();
        target = p;
        displayName = null;
        connection();
        gcEvents.start();
        LOG.infov("Heimdall standalone: now watching {0}", name());
    }

    @Override
    public synchronized MBeanServerConnection connection() throws IOException {
        if (connection != null) return connection;
        if (target == null) throw new IOException("no JVM chosen yet");
        JMXServiceURL url = new JMXServiceURL(serviceUrl());
        Map<String, Object> env = username.<Map<String, Object>>map(
                u -> Map.of(JMXConnector.CREDENTIALS, new String[]{u, password.orElse("")})).orElse(Map.of());
        JMXConnector opened = JMXConnectorFactory.connect(url, env);
        connector = opened;
        connection = opened.getMBeanServerConnection();
        proxies.clear();
        proxyLists.clear();
        return connection;
    }

    /** Checks the connection; reconnects and listens to GC again when it was lost. */
    @Scheduled(every = "5s", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void heartbeat() {
        if (target == null) return;
        MBeanServerConnection current = connection;
        if (current != null) {
            try {
                current.getMBeanCount();
                return;
            } catch (IOException e) {
                LOG.warnv("Heimdall standalone: lost {0} ({1})", name(), e.getMessage());
                gcEvents.stop();
                drop();
            }
        }
        try {
            connection();
            gcEvents.start();
            LOG.infov("Heimdall standalone: connected to {0}", name());
        } catch (IOException e) {
            LOG.debugv("still can''t reach {0}: {1}", target, e.getMessage());
        }
    }

    private synchronized void drop() {
        try {
            if (connector != null) connector.close();
        } catch (IOException ignored) {
            // it is gone anyway
        }
        connector = null;
        connection = null;
        proxies.clear();
        proxyLists.clear();
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends PlatformManagedObject> T mxBean(Class<T> type) {
        return (T) proxies.computeIfAbsent(type, t -> {
            try {
                return ManagementFactory.getPlatformMXBean(connection(), type);
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends PlatformManagedObject> List<T> mxBeans(Class<T> type) {
        return (List<T>) proxyLists.computeIfAbsent(type, t -> {
            try {
                return List.copyOf(ManagementFactory.getPlatformMXBeans(connection(), type));
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    String serviceUrl() throws IOException {
        String t = target.trim();
        if (t.startsWith("service:jmx:")) return t;
        String pid = t.startsWith("pid:") ? t.substring(4) : t;
        if (pid.chars().allMatch(Character::isDigit) && !pid.isEmpty()) return attach(pid);
        int colon = t.lastIndexOf(':');
        if (colon > 0) return "service:jmx:rmi:///jndi/rmi://" + t + "/jmxrmi";
        throw new IOException("heimdall.standalone.target must be a pid, host:port or a service:jmx URL, not " + t);
    }

    private String attach(String pid) throws IOException {
        try {
            for (VirtualMachineDescriptor vm : VirtualMachine.list()) {
                if (vm.id().equals(pid)) displayName = "pid " + pid + " (" + vm.displayName().split(" ")[0] + ")";
            }
            VirtualMachine vm = VirtualMachine.attach(pid);
            try {
                return vm.startLocalManagementAgent();
            } finally {
                vm.detach();
            }
        } catch (com.sun.tools.attach.AttachNotSupportedException e) {
            throw new IOException("can't attach to pid " + pid + ": " + e.getMessage(), e);
        }
    }
}
