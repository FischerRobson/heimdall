package com.fischer.heimdall.security;

/**
 * One action through Heimdall.
 *
 * @param actor   "session 1a2b3c4d" (a hash of the session, never the id), "bearer token" or "anonymous"
 * @param address the client's address
 * @param role    read or admin; refused attempts by read sessions are kept too
 * @param status  the HTTP status it got
 */
public record AuditEntry(long timestamp, String actor, String address, String role,
                         String method, String path, int status) {}
