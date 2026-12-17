package com.fischer.heimdall.security;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class AuditEntry {
    private final long timestamp;
    private final String actor;
    private final String address;
    private final String role;
    private final String method;
    private final String path;
    private final int status;
}
