package com.fischer.heimdall.alerts;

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
