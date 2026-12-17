package com.fischer.heimdall.runtime;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class LoggerView {
    private final String name;
    private final String level;
    private final String effectiveLevel;
    private final boolean changed;
}
