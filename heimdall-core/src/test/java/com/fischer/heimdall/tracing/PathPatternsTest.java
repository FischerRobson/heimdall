package com.fischer.heimdall.tracing;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class PathPatternsTest {

    private final PathPatterns patterns = PathPatterns.of(List.of(
            "/health", "/static/**", "/api/*/ping", "/v?/status", " ", "files/*.txt"));

    @Test
    void exactPaths() {
        assertTrue(patterns.matches("/health"));
        assertTrue(patterns.matches("/health/"));
        assertFalse(patterns.matches("/healthz"));
        assertFalse(patterns.matches("/health/live"));
    }

    @Test
    void doubleStarCrossesSegmentsAndMatchesTheFolderItself() {
        assertTrue(patterns.matches("/static"));
        assertTrue(patterns.matches("/static/app.js"));
        assertTrue(patterns.matches("/static/css/site.css"));
        assertFalse(patterns.matches("/statics/app.js"));
    }

    @Test
    void singleStarStaysInOneSegment() {
        assertTrue(patterns.matches("/api/orders/ping"));
        assertFalse(patterns.matches("/api/orders/1/ping"));
        assertTrue(patterns.matches("/files/a.txt"));
        assertFalse(patterns.matches("/files/a.json"));
    }

    @Test
    void questionMarkIsOneCharacter() {
        assertTrue(patterns.matches("/v1/status"));
        assertFalse(patterns.matches("/v10/status"));
    }

    @Test
    void regexCharactersAreLiteral() {
        PathPatterns dots = PathPatterns.of(List.of("/a.b"));
        assertTrue(dots.matches("/a.b"));
        assertFalse(dots.matches("/axb"));
    }

    @Test
    void nothingConfiguredMatchesNothing() {
        assertFalse(PathPatterns.of(null).matches("/x"));
        assertFalse(PathPatterns.of(List.of()).matches("/x"));
        assertFalse(PathPatterns.of(List.of("  ")).matches("/x"));
    }
}
