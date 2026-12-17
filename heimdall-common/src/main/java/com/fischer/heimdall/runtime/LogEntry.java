package com.fischer.heimdall.runtime;

/** One captured log record. {@code seq} grows by one per record, so clients can spot gaps. */
public record LogEntry(
        long seq,
        long timestamp,
        String level,
        String logger,
        String thread,
        String message,
        String stackTrace
) {}
