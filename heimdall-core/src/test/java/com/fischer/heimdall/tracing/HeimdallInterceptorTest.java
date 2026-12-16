package com.fischer.heimdall.tracing;

import com.fischer.heimdall.beans.MethodStatsRegistry;
import com.fischer.heimdall.beans.MethodStatsView;
import io.quarkus.test.junit.QuarkusTest;
import io.smallrye.mutiny.Uni;
import jakarta.inject.Inject;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import sample.SampleService;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

@QuarkusTest
class HeimdallInterceptorTest {

    @Inject
    TraceContext traceContext;

    @Inject
    SampleService sampleService;

    @Inject
    MethodStatsRegistry statsRegistry;

    @BeforeEach
    void resetStats() {
        statsRegistry.reset();
    }

    @AfterEach
    void cleanup() {
        traceContext.endTrace();
    }

    @Test
    void recordsSpanWithTagsAndMasksSensitiveArguments() {
        traceContext.startTrace(HeimdallTrace.builder().id("t").build());

        sampleService.greet("ana", "hunter2");

        HeimdallTrace trace = traceContext.endTrace();
        assertEquals(1, trace.getSpans().size());

        HeimdallSpan span = trace.getSpans().get(0);
        assertEquals("SampleService", span.getClassName());
        assertEquals("greet", span.getMethodName());
        assertEquals("service", span.getLayer());
        assertEquals("ana", span.getTags().get("name"));
        assertEquals("***", span.getTags().get("password"));
        assertEquals("String", span.getTags().get("returnType"));
        assertNull(span.getError());
    }

    @Test
    void doesNothingWithoutActiveTrace() {
        assertEquals("hello bob", sampleService.greet("bob", "x"));
        assertFalse(traceContext.hasActiveTrace());
    }

    @Test
    void exceptionMarksSpanAndPopsIt() {
        traceContext.startTrace(HeimdallTrace.builder().id("t").build());

        assertThrows(IllegalStateException.class, sampleService::fail);
        assertNull(traceContext.currentSpan(), "failed span must be popped from the stack");

        HeimdallSpan span = traceContext.endTrace().getSpans().get(0);
        assertEquals("boom", span.getError());
    }

    @Test
    void errorWithoutMessageStillPopsSpanAndIsMarked() {
        traceContext.startTrace(HeimdallTrace.builder().id("t").build());

        assertThrows(AssertionError.class, sampleService::failWithError);
        // the next span must be a root, not a child of the failed one
        sampleService.greet("x", "y");

        HeimdallTrace trace = traceContext.endTrace();
        assertEquals(2, trace.getSpans().size());
        assertEquals("AssertionError", trace.getSpans().get(0).getError());
        assertNull(trace.getSpans().get(1).getParentId());
    }

    // --- reactive return types ------------------------------------------------------

    @Test
    void uniIsTimedUntilItsItemArrives() {
        traceContext.startTrace(HeimdallTrace.builder().id("t").build());

        Uni<String> uni = sampleService.slowUni(150);
        assertNull(traceContext.currentSpan(), "the span leaves the stack when the method returns");
        assertEquals("done", uni.await().atMost(Duration.ofSeconds(5)));

        HeimdallSpan span = traceContext.endTrace().getSpans().get(0);
        assertTrue(span.getDuration() >= 150, "duration was " + span.getDuration() + " ms");
        assertTrue(stats("slowUni").avgMs() >= 150);
    }

    @Test
    void uniFailureIsRecordedAsAnError() {
        traceContext.startTrace(HeimdallTrace.builder().id("t").build());

        Uni<String> uni = sampleService.failingUni();
        assertEquals(0, stats("failingUni").calls(), "nothing has run before subscription");
        assertThrows(IllegalStateException.class, () -> uni.await().atMost(Duration.ofSeconds(5)));

        assertEquals("async boom", traceContext.endTrace().getSpans().get(0).getError());
        assertEquals(1, stats("failingUni").errors());
    }

    @Test
    void completionStageFailureIsUnwrappedAndRecorded() {
        CompletableFuture<String> future = sampleService.failingStage().toCompletableFuture();
        assertThrows(Exception.class, () -> future.get(5, TimeUnit.SECONDS));

        MethodStatsView view = stats("failingStage");
        assertEquals(1, view.errors());
        assertTrue(view.lastError().startsWith("IllegalStateException: stage boom"), view.lastError());
    }

    @Test
    void multiIsRecordedOnceWhenItCompletes() {
        assertEquals(List.of(1, 2, 3), sampleService.numbers().collect().asList()
                .await().atMost(Duration.ofSeconds(5)));

        MethodStatsView view = stats("numbers");
        assertEquals(1, view.calls());
        assertEquals(0, view.errors());
    }

    private MethodStatsView stats(String method) {
        return statsRegistry.snapshot().stream()
                .filter(b -> b.id().equals(SampleService.class.getName()))
                .flatMap(b -> b.methods().stream())
                .filter(m -> m.method().equals(method))
                .findFirst()
                .orElse(new MethodStatsView(method, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, null, null));
    }
}
