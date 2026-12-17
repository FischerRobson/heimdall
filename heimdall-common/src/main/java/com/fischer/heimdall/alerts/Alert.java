package com.fischer.heimdall.alerts;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class Alert {
    private final String id;
    private final String rule;
    private final String subject;
    private final String status;
    private final double value;
    private final double threshold;
    private final String unit;
    private final String message;
    private final long startedAt;
    private final long firedAt;
    private final long resolvedAt;
}
