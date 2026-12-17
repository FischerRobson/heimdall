package com.fischer.heimdall.metrics;

/** CPU used by one thread since the previous sample, as % of one core. */
public record ThreadCpu(long id, String name, String state, double cpuPercent) {}
