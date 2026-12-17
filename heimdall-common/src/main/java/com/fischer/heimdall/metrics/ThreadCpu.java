package com.fischer.heimdall.metrics;

public record ThreadCpu(long id, String name, String state, double cpuPercent) {}
