package com.fischer.heimdall.hibernate;

public record SqlStats(String sql, long count, long timed, double avgMs, double maxMs, double totalMs) {}
