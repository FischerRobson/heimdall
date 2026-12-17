package com.fischer.heimdall.standalone;

import io.quarkus.test.common.QuarkusTestResourceLifecycleManager;

import javax.management.remote.JMXConnectorServer;
import javax.management.remote.JMXConnectorServerFactory;
import javax.management.remote.JMXServiceURL;
import java.lang.management.ManagementFactory;
import java.net.ServerSocket;
import java.rmi.registry.LocateRegistry;
import java.util.Map;

/**
 * Exposes the test JVM's own MBeans over JMX/RMI on a free port, so the standalone app
 * reads "a remote JVM" through the real remote path (MXBean proxies over RMI).
 */
public class JmxServer implements QuarkusTestResourceLifecycleManager {

    private JMXConnectorServer server;

    @Override
    public Map<String, String> start() {
        try {
            int port;
            try (ServerSocket socket = new ServerSocket(0)) {
                port = socket.getLocalPort();
            }
            LocateRegistry.createRegistry(port);
            JMXServiceURL url = new JMXServiceURL("service:jmx:rmi:///jndi/rmi://localhost:" + port + "/jmxrmi");
            server = JMXConnectorServerFactory.newJMXConnectorServer(url, null, ManagementFactory.getPlatformMBeanServer());
            server.start();
            return Map.of("heimdall.standalone.target", "localhost:" + port);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    @Override
    public void stop() {
        try {
            if (server != null) server.stop();
        } catch (Exception ignored) {
            // the test is over
        }
    }
}
