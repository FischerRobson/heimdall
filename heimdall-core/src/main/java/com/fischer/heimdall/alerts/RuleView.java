package com.fischer.heimdall.alerts;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class RuleView {
    private final String key;
    private final String description;
    private final String unit;
    private final boolean enabled;
    private final double threshold;
    private final long forMs;
}
