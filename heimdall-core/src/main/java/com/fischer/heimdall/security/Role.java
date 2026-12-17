package com.fischer.heimdall.security;

import io.vertx.ext.web.RoutingContext;

public enum Role {
    READ, ADMIN;

    static final String KEY = "heimdall.role";

    public static Role of(RoutingContext rc) {
        Object role = rc == null ? null : rc.get(KEY);
        return role instanceof Role r ? r : ADMIN;
    }

    public String key() {
        return name().toLowerCase();
    }
}
