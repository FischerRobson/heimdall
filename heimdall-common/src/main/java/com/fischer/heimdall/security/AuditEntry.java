package com.fischer.heimdall.security;

public record AuditEntry(long timestamp, String actor, String address, String role,
                         String method, String path, int status) {}
