package com.fischer.heimdall.runtime;

public record LogEntry(
        long seq,
        long timestamp,
        String level,
        String logger,
        String thread,
        String message,
        String stackTrace
) {}
