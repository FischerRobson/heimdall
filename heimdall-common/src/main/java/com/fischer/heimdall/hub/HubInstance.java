package com.fischer.heimdall.hub;







import java.util.Map;

public record HubInstance(String name, String url, String token, String source, Map<String, String> labels) {}
