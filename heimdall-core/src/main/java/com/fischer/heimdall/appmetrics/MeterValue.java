package com.fischer.heimdall.appmetrics;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.Map;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class MeterValue {
    private final String name;
    private final String type;
    private final String unit;
    private final Map<String, String> tags;
    private final Map<String, Double> values;
}
