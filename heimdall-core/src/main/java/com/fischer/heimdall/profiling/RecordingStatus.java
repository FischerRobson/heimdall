package com.fischer.heimdall.profiling;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.time.Instant;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class RecordingStatus {
    private final String state;
    private final Instant startedAt;
    private final Long durationSeconds;
}
