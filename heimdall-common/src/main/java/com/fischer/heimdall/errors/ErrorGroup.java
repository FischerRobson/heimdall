package com.fischer.heimdall.errors;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;
import java.util.Set;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class ErrorGroup {
    private final String id;
    private final String kind;
    private final String type;
    private final String location;
    private final String message;
    private final long count;
    private final long lastMinute;
    private final long firstSeen;
    private final long lastSeen;
    private final Set<String> sources;
    private final List<String> traceIds;
    private final List<String> stack;
}
