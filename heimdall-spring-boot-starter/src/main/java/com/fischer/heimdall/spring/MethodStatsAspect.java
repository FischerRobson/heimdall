package com.fischer.heimdall.spring;

import com.fischer.heimdall.tracing.HeimdallSpan;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.reflect.MethodSignature;

import java.util.List;
import java.util.UUID;

/**
 * Method stats and spans for the application's controllers, services, repositories and
 * components (in heimdall.tracing.packages, by default the application's own packages).
 */
@Aspect
public class MethodStatsAspect {

    private final HeimdallState state;
    private final SpringTraceContext context;
    private final List<String> packages;

    MethodStatsAspect(HeimdallState state, SpringTraceContext context, List<String> packages) {
        this.state = state;
        this.context = context;
        this.packages = packages.stream().map(p -> p.endsWith(".") ? p : p + ".").toList();
    }

    @Around("(within(@org.springframework.stereotype.Service *) || within(@org.springframework.stereotype.Repository *)"
            + " || within(@org.springframework.stereotype.Controller *) || within(@org.springframework.web.bind.annotation.RestController *)"
            + " || within(@org.springframework.stereotype.Component *)) && execution(public * *(..))"
            + " && !within(com.fischer.heimdall..*)")
    public Object around(ProceedingJoinPoint call) throws Throwable {
        Class<?> type = call.getSignature().getDeclaringType();
        if (!watched(type.getName())) return call.proceed();
        String method = ((MethodSignature) call.getSignature()).getMethod().getName();
        HeimdallSpan span = null;
        if (context.current() != null) {
            span = HeimdallSpan.builder()
                    .id(UUID.randomUUID().toString())
                    .className(type.getSimpleName())
                    .methodName(method)
                    .layer(layer(type.getSimpleName()))
                    .startTime(System.currentTimeMillis())
                    .build();
            context.push(span);
        }
        long start = System.nanoTime();
        Throwable failure = null;
        try {
            return call.proceed();
        } catch (Throwable e) {
            failure = e;
            throw e;
        } finally {
            long elapsed = System.nanoTime() - start;
            state.methods.record(type.getName(), method, elapsed, failure);
            if (span != null) {
                span.setDuration(elapsed / 1_000_000);
                span.setError(failure == null ? null : failure.getMessage() != null ? failure.getMessage() : failure.getClass().getSimpleName());
                context.pop(span);
            }
        }
    }

    private boolean watched(String className) {
        for (String p : packages) if (className.startsWith(p)) return true;
        return false;
    }

    static String layer(String className) {
        if (className.endsWith("Resource") || className.endsWith("Controller")) return "resource";
        if (className.endsWith("Service")) return "service";
        if (className.endsWith("Repository") || className.endsWith("Dao")) return "repository";
        return "unknown";
    }
}
