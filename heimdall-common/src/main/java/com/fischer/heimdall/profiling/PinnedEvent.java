package com.fischer.heimdall.profiling;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class PinnedEvent {
    private final long timestamp;
    private final long durationMs;
    private final String thread;
    private final List<String> stackTrace;
}
