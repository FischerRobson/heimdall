package com.fischer.heimdall.connections;

public enum ConnectionStatus {
    UP,
    DOWN,
    DEGRADED,
    // configured or present, but its health couldn't be checked
    UNKNOWN
}
