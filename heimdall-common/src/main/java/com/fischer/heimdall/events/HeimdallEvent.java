package com.fischer.heimdall.events;

/**
 * Something that happened at one moment and helps read a chart: a deploy, a long GC
 * pause, a log level changed by hand.
 *
 * @param type startup, gc, log-level, scheduler, cache, error
 */
public record HeimdallEvent(long seq, long timestamp, String type, String message) {}
