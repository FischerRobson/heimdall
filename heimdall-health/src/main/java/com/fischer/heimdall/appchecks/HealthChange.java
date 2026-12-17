package com.fischer.heimdall.appchecks;

public record HealthChange(long timestamp, String check, String from, String to) {}
