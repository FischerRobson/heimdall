package com.fischer.heimdall.live;

public record LiveMessage(String channel, boolean initial, Object data) {}
