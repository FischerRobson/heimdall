package com.fischer.heimdall.errors;

import java.util.List;
import java.util.Set;

/**
 * One kind of failure: the same exception type thrown from the same place.
 *
 * @param kind       error, or warning (likely a problem without failing, e.g. an N+1 query)
 * @param location   first frame that is the application's ("com.acme.OrderService.create:42")
 * @param message    latest message, secrets masked
 * @param lastMinute occurrences in the last 60 seconds
 * @param sources    where it was seen: trace (an HTTP 5xx), method (a monitored bean), log (ERROR with a throwable)
 * @param traceIds   latest traces it failed, newest last
 * @param stack      sample stack, frames only, at most 40
 */
public record ErrorGroup(
        String id,
        String kind,
        String type,
        String location,
        String message,
        long count,
        long lastMinute,
        long firstSeen,
        long lastSeen,
        Set<String> sources,
        List<String> traceIds,
        List<String> stack) {}
