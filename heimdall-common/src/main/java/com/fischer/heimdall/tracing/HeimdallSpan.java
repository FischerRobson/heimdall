package com.fischer.heimdall.tracing;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Getter
@Setter
@Builder
public class HeimdallSpan {
    private String id;
    private String parentId;
    private String className;
    private String methodName;
    private String layer;
    private long startTime;
    // set when the call completes — for a reactive method that can be on another
    // thread, after the response was already sent
    private volatile long duration;
    private volatile String error;
    // concurrent: Heimdall.tag() can run on whatever thread a reactive pipeline uses
    @Builder.Default
    private Map<String, String> tags = new ConcurrentHashMap<>();
}