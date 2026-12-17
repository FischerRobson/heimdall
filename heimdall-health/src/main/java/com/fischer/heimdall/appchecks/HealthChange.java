package com.fischer.heimdall.appchecks;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class HealthChange {
    private final long timestamp;
    private final String check;
    private final String from;
    private final String to;
}
