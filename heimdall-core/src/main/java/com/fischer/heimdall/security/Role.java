package com.fischer.heimdall.security;

import io.vertx.ext.web.RoutingContext;

/**
 * What a caller may do. {@link #ADMIN} holds heimdall.auth.token (or no token is set
 * at all); {@link #READ} holds heimdall.auth.read-token: every page, but no action that
 * changes the application or pauses the JVM.
 */
public enum Role {
    READ, ADMIN;

    static final String KEY = "heimdall.role";

    /** The role the guard gave this request; ADMIN when it didn't run (no auth needed). */
    public static Role of(RoutingContext rc) {
        Object role = rc == null ? null : rc.get(KEY);
        return role instanceof Role r ? r : ADMIN;
    }

    public String key() {
        return name().toLowerCase();
    }
}
