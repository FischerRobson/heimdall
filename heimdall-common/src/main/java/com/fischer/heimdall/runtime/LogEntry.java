package com.fischer.heimdall.runtime;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class LogEntry {
    private final long seq;
    private final long timestamp;
    private final String level;
    private final String logger;
    private final String thread;
    private final String message;
    private final String stackTrace;
}
