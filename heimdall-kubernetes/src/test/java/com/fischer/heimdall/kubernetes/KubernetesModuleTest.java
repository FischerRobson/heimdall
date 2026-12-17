package com.fischer.heimdall.kubernetes;

import io.fabric8.kubernetes.api.model.ContainerBuilder;
import io.fabric8.kubernetes.api.model.ContainerStatusBuilder;
import io.fabric8.kubernetes.api.model.EventBuilder;
import io.fabric8.kubernetes.api.model.IntOrString;
import io.fabric8.kubernetes.api.model.Pod;
import io.fabric8.kubernetes.api.model.PodBuilder;
import io.fabric8.kubernetes.api.model.Quantity;
import io.fabric8.kubernetes.client.KubernetesClient;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.kubernetes.client.WithKubernetesTestServer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.*;

@QuarkusTest
@WithKubernetesTestServer
class KubernetesModuleTest {

    // the application's client, pointed at the mock server (the mock's own class moved
    // between Quarkus versions; this works on all of them)
    @jakarta.inject.Inject
    KubernetesClient client;

    @BeforeEach
    void pods() {
        String ns = client.getNamespace();
        client.pods().inNamespace(ns).resource(pod("shop-orders-1", "Running", "127.0.0.1", 0, null)).createOr(p -> p.update());
        client.pods().inNamespace(ns).resource(pod("shop-orders-2", "Running", "127.0.0.1", 3, "OOMKilled")).createOr(p -> p.update());
        client.pods().inNamespace(ns).resource(new PodBuilder().withNewMetadata().withName("other").addToLabels("app", "else")
                .endMetadata().build()).createOr(p -> p.update());
        client.v1().events().inNamespace(ns).resource(new EventBuilder().withNewMetadata().withName("e1").endMetadata()
                .withNewInvolvedObject().withName("shop-orders-2").withKind("Pod").endInvolvedObject()
                .withType("Warning").withReason("BackOff").withMessage("Back-off restarting failed container")
                .withCount(4).withLastTimestamp("2026-12-16T10:00:00Z").build()).createOr(e -> e.update());
    }

    private static Pod pod(String name, String phase, String ip, int restarts, String lastReason) {
        var status = new ContainerStatusBuilder().withName("app").withReady(lastReason == null).withRestartCount(restarts)
                .withNewState().withNewRunning().endRunning().endState();
        if (lastReason != null) {
            status.withNewLastState().withNewTerminated().withReason(lastReason).withExitCode(137).endTerminated().endLastState();
        }
        return new PodBuilder()
                .withNewMetadata().withName(name).addToLabels("app", "shop").endMetadata()
                .withNewSpec().withNodeName("node-a").withContainers(new ContainerBuilder().withName("app").withImage("shop:1")
                        .withNewResources().withRequests(Map.of("memory", new Quantity("256Mi"), "cpu", new Quantity("250m")))
                        .withLimits(Map.of("memory", new Quantity("512Mi"))).endResources()
                        .withNewReadinessProbe().withNewHttpGet().withPath("/q/health/ready").withPort(new IntOrString(8080)).endHttpGet()
                        .withPeriodSeconds(5).endReadinessProbe()
                        .build()).endSpec()
                .withNewStatus().withPhase(phase).withPodIP(ip).withContainerStatuses(status.build()).endStatus()
                .build();
    }

    @Test
    void showsThePodsWithLimitsRestartsProbesAndEvents() {
        given().get("/heimdall/api/kubernetes/pods").then().statusCode(200)
                .body("available", is(true))
                .body("selector", is("app=shop"))
                .body("pods.name", contains("shop-orders-1", "shop-orders-2"))
                .body("pods[1].restarts", is(3))
                .body("pods[1].containers[0].lastTermination", startsWith("OOMKilled (exit 137"))
                .body("pods[1].containers[0].requests.memory", is("256Mi"))
                .body("pods[1].containers[0].limits.memory", is("512Mi"))
                .body("pods[1].containers[0].probes.readiness", is("GET /q/health/ready :8080 every 5s, fails after 3"))
                .body("pods[1].events[0].reason", is("BackOff"))
                .body("pods[0].events", empty());
    }

    @Test
    void theHubFindsThePodsAndReadsThem() {
        given().get("/heimdall/api/hub").then().statusCode(200)
                .body("enabled", is(true))
                .body("instances.name", contains("shop-orders-1", "shop-orders-2"))
                .body("instances[0].source", is("kubernetes"))
                .body("instances[0].labels.node", is("node-a"))
                .body("instances[0].status", is("up"));
    }
}
