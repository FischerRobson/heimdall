package com.fischer.heimdall.hibernate;

/**
 * One normalized statement's numbers since start (or the last reset).
 *
 * @param timed how many executions had a measured time (all of them with SqlTimingListener on)
 */
public record SqlStats(String sql, long count, long timed, double avgMs, double maxMs, double totalMs) {}
