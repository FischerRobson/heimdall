package com.fischer.heimdall.events;

public record HeimdallEvent(long seq, long timestamp, String type, String message) {}
