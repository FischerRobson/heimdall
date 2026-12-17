package com.fischer.heimdall.appchecks;

import java.util.List;
import java.util.Map;

/**
 * One check as last read.
 *
 * @param kinds  liveness, readiness, startup or wellness: where the check is registered
 * @param status UP or DOWN
 * @param since  when it last changed status (or was first seen)
 */
public record HealthCheckState(String name, List<String> kinds, String status, Map<String, Object> data, long since) {}
