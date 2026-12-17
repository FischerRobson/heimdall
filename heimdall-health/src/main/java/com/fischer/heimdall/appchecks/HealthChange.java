package com.fischer.heimdall.appchecks;

/** A check that changed status; from is null when the check first appeared. */
public record HealthChange(long timestamp, String check, String from, String to) {}
