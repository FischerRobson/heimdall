package com.fischer.heimdall.runtime;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class ConfigEntry {
    private final String name;
    private final String value;
    private final String source;
    private final int ordinal;
    private final boolean masked;
}
