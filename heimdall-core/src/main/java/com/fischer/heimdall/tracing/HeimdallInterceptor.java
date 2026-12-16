package com.fischer.heimdall.tracing;

import com.fischer.heimdall.beans.MethodStatsRegistry;
import com.fischer.heimdall.config.HeimdallSettings;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.annotation.Priority;
import jakarta.interceptor.AroundInvoke;
import jakarta.interceptor.Interceptor;
import jakarta.interceptor.InvocationContext;
import lombok.RequiredArgsConstructor;
import org.eclipse.microprofile.config.inject.ConfigProperty;

import java.lang.reflect.Parameter;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletionException;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.atomic.AtomicBoolean;

@Interceptor
@Priority(Interceptor.Priority.APPLICATION)
@RequiredArgsConstructor
@HeimdallMonitor
public class HeimdallInterceptor {

    private static final int MAX_TAG_VALUE_LENGTH = 200;

    private final TraceContext traceContext;
    private final MethodStatsRegistry statsRegistry;
    private final com.fischer.heimdall.errors.ErrorRegistry errors;

    @ConfigProperty(name = "heimdall.tracing.packages")
    Optional<String> tracingPackages;

    // more classes to trace, beyond the packages or the name convention: class globs
    // (com.acme.**.*Handler) or annotations (@com.acme.Traced)
    @ConfigProperty(name = "heimdall.tracing.include")
    Optional<List<String>> include;

    private volatile ClassMatcher includeMatcher;

    private final HeimdallSettings settings;

    @AroundInvoke
    public Object intercept(InvocationContext ctx) throws Exception {
        // the target is the generated subclass; its superclass is the bean class itself
        Class<?> beanClass = ctx.getTarget().getClass().getSuperclass();
        if (!settings.isEnabled() || IS_INTERNAL.get(beanClass)) {
            return ctx.proceed();
        }

        // stats are collected on every call — scheduler and messaging calls have no
        // HTTP trace but still count. A span is only built when a trace is active.
        HeimdallSpan span = traceContext.hasActiveTrace() && shouldTrace(beanClass)
                ? startSpan(beanClass, ctx)
                : null;
        HeimdallTrace trace = traceContext.current();
        Call call = new Call(beanClass.getName(), ctx.getMethod().getName(), span, trace == null ? null : trace.getId());

        long start = System.nanoTime();
        Object result;
        try {
            result = ctx.proceed();
        } catch (Throwable t) {
            // Throwable, not Exception — an Error (StackOverflowError, AssertionError...)
            // must also be recorded
            call.finish(System.nanoTime() - start, t);
            throw t;
        } finally {
            // the span leaves the stack when the method returns, even for a reactive one:
            // calls the caller makes afterwards are its siblings, not its children
            if (span != null) traceContext.popSpan(span);
        }

        if (span != null && result != null) {
            span.getTags().put("returnType", result.getClass().getSimpleName());
        }

        // a reactive method returns before its work runs — record the call when the
        // pipeline really ends, otherwise it would take ~0 ms and never fail
        Object tracked = trackAsync(result, call, start);
        if (tracked != null && ctx.getMethod().getReturnType().isInstance(tracked)) {
            return tracked;
        }

        call.finish(System.nanoTime() - start, null);
        return result;
    }

    /**
     * Wraps a Uni, Multi or CompletionStage so the call is recorded when it terminates;
     * null for any other result. Only the first termination counts. Uni and Multi are
     * lazy, so their timing starts at subscription, when their work starts.
     */
    private Object trackAsync(Object result, Call call, long start) {
        if (result instanceof Uni<?> uni) {
            return Uni.createFrom().deferred(() -> {
                long subscribedAt = System.nanoTime();
                return uni.onTermination().invoke((item, failure, cancelled) ->
                        call.finish(System.nanoTime() - subscribedAt, failure));
            });
        }
        if (result instanceof Multi<?> multi) {
            return Multi.createFrom().deferred(() -> {
                long subscribedAt = System.nanoTime();
                return multi.onTermination().invoke((failure, cancelled) ->
                        call.finish(System.nanoTime() - subscribedAt, failure));
            });
        }
        if (result instanceof CompletionStage<?> stage) {
            return stage.whenComplete((value, failure) ->
                    call.finish(System.nanoTime() - start, unwrap(failure)));
        }
        return null;
    }

    // CompletableFuture reports failures wrapped in a CompletionException
    private static Throwable unwrap(Throwable t) {
        return t instanceof CompletionException && t.getCause() != null ? t.getCause() : t;
    }

    /** One intercepted call: records its stats and closes its span exactly once. */
    final class Call {
        private final String className;
        private final String methodName;
        private final HeimdallSpan span;
        private final String traceId;
        private final AtomicBoolean finished = new AtomicBoolean();

        Call(String className, String methodName, HeimdallSpan span, String traceId) {
            this.className = className;
            this.methodName = methodName;
            this.span = span;
            this.traceId = traceId;
        }

        void finish(long elapsedNanos, Throwable failure) {
            if (!finished.compareAndSet(false, true)) return;
            statsRegistry.record(className, methodName, elapsedNanos, failure);
            if (failure != null && !com.fischer.heimdall.beans.MethodStats.isClientError(failure)) {
                errors.record(failure, com.fischer.heimdall.errors.ErrorRegistry.Source.METHOD, traceId);
            }
            if (span != null) {
                span.setDuration(elapsedNanos / 1_000_000);
                span.setError(failure == null ? null
                        : failure.getMessage() != null ? failure.getMessage() : failure.getClass().getSimpleName());
            }
        }
    }

    private HeimdallSpan startSpan(Class<?> beanClass, InvocationContext ctx) {
        String className = beanClass.getSimpleName();
        HeimdallSpan span = HeimdallSpan.builder()
                .id(UUID.randomUUID().toString())
                .className(className)
                .methodName(ctx.getMethod().getName())
                .layer(detectLayer(className))
                .startTime(System.currentTimeMillis())
                .build();

        tagArguments(span, ctx);
        traceContext.startSpan(span);
        return span;
    }

    // automatic tags — captures actual values for simple/printable argument types
    // (String, numbers, booleans, enums) and just the class name for anything else,
    // so we never dump arbitrary/potentially sensitive object graphs into a trace.
    // App code can add richer, intentional context via Heimdall.tag(key, value).
    private void tagArguments(HeimdallSpan span, InvocationContext ctx) {
        Object[] values = ctx.getParameters();
        if (values == null || values.length == 0) return;

        Parameter[] params = ctx.getMethod().getParameters();
        for (int i = 0; i < values.length; i++) {
            String name = i < params.length ? params[i].getName() : "arg" + i;
            // same rules as headers and bodies: checked before the raw value is ever kept
            span.getTags().put(name, Redactor.isSensitiveName(name) ? Redactor.MASK : describeArgument(values[i]));
        }
    }

    private String describeArgument(Object value) {
        if (value == null) return "null";
        // instanceof Enum covers constant-specific class bodies too (e.g. enum X { A { ... } }),
        // where getClass() returns the anonymous per-constant subclass, not the enum type itself.
        if (value instanceof CharSequence || value instanceof Number || value instanceof Boolean
                || value instanceof Character || value instanceof Enum<?>) {
            String s = String.valueOf(value);
            return s.length() > MAX_TAG_VALUE_LENGTH ? s.substring(0, MAX_TAG_VALUE_LENGTH) + "..." : s;
        }
        return value.getClass().getSimpleName();
    }

    // framework internals and Heimdall itself — neither traced nor counted.
    // Cached per class: this runs on every intercepted call.
    private static final ClassValue<Boolean> IS_INTERNAL = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            String name = type.getName();
            return name.startsWith("io.quarkus")
                    || name.startsWith("jakarta")
                    || name.startsWith("org.apache.camel")
                    || name.startsWith("io.netty")
                    || name.startsWith("org.jboss")
                    || name.startsWith("io.smallrye")
                    || name.startsWith("io.vertx")
                    || name.startsWith("com.fischer.heimdall.");
        }
    };

    private boolean shouldTrace(Class<?> beanClass) {
        String className  = beanClass.getName();
        String simpleName = beanClass.getSimpleName();

        if (included(beanClass)) return true;

        // strategy B — configured packages
        if (tracingPackages.isPresent()) {
            String[] packages = tracingPackages.get().split(",");
            for (String pkg : packages) {
                if (className.startsWith(pkg.trim())) return true;
            }
            return false;
        }

        // strategy C — class name suffix convention
        return simpleName.endsWith("Resource")
                || simpleName.endsWith("Controller")
                || simpleName.endsWith("Service")
                || simpleName.endsWith("Repository")
                || simpleName.endsWith("Dao");
    }

    private boolean included(Class<?> beanClass) {
        ClassMatcher matcher = includeMatcher;
        if (matcher == null) {
            matcher = ClassMatcher.of(include == null ? null : include.orElse(null));
            includeMatcher = matcher;
        }
        return matcher.matches(beanClass);
    }

    private String detectLayer(String className) {
        if (className.endsWith("Resource") || className.endsWith("Controller")) return "resource";
        if (className.endsWith("Service"))                                       return "service";
        if (className.endsWith("Repository") || className.endsWith("Dao"))       return "repository";
        return "unknown";
    }
}