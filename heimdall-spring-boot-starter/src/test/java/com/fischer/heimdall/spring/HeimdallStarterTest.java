package com.fischer.heimdall.spring;

import example.app.TestApp;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = TestApp.class, webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"heimdall.enabled=true", "heimdall.auth.token=secret", "heimdall.auth.read-token=look"})
class HeimdallStarterTest {

    @LocalServerPort
    int port;

    private final HttpClient http = HttpClient.newHttpClient();

    private HttpResponse<String> send(String method, String path, String token) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .method(method, HttpRequest.BodyPublishers.noBody());
        if (token != null) request.header("Authorization", "Bearer " + token);
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
    }

    @Test
    void theApiNeedsAToken() throws Exception {
        assertEquals(401, send("GET", "/heimdall/api/metrics", null).statusCode());
        assertEquals(200, send("GET", "/heimdall/api/metrics", "look").statusCode());
        assertEquals(403, send("POST", "/heimdall/api/threads/dump", "look").statusCode());
        assertEquals(200, send("POST", "/heimdall/api/threads/dump", "secret").statusCode());
    }

    @Test
    void authStatusStaysOpen() throws Exception {
        HttpResponse<String> status = send("GET", "/heimdall/api/auth/status", null);
        assertEquals(200, status.statusCode());
        assertTrue(status.body().contains("\"required\":true"));
    }

    @Test
    void featuresHideTheUnsupportedPages() throws Exception {
        HttpResponse<String> features = send("GET", "/heimdall/api/features", "look");
        assertTrue(features.body().contains("\"page.conns\":false"), features.body());
    }

    @Test
    void requestsBecomeTracesAndEndpointStats() throws Exception {
        assertEquals(200, send("GET", "/hello", null).statusCode());
        assertTrue(send("GET", "/heimdall/api/traces", "look").body().contains("/hello"));
        assertTrue(send("GET", "/heimdall/api/endpoints/stats", "look").body().contains("/hello"));
        assertTrue(send("GET", "/heimdall/api/beans/stats", "look").body().contains("GreetingService"));
    }

    @Test
    void theBeanGraphShowsTheApplicationsBeans() throws Exception {
        String graph = send("GET", "/heimdall/api/beans/graph", "look").body();
        assertTrue(graph.contains("GreetingService") && graph.contains("GreetingController"), graph);
    }
}
