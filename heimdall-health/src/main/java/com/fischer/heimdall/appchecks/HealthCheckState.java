package com.fischer.heimdall.appchecks;







import java.util.List;
import java.util.Map;

public record HealthCheckState(String name, List<String> kinds, String status, Map<String, Object> data, long since) {}
