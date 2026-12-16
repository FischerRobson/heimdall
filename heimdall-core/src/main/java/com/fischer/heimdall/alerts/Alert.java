package com.fischer.heimdall.alerts;

/**
 * @param subject  what the value is about: the endpoint, the pool, the consumer; empty for the JVM itself
 * @param status   pending (above the threshold, not for long enough yet), firing or resolved
 * @param firedAt  0 while pending
 * @param resolvedAt 0 until resolved
 */
public record Alert(
        String id,
        String rule,
        String subject,
        String status,
        double value,
        double threshold,
        String unit,
        String message,
        long startedAt,
        long firedAt,
        long resolvedAt) {}
