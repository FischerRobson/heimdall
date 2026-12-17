package com.fischer.heimdall.live;

/**
 * What the live socket sends.
 *
 * @param channel metrics, alerts, events, traces, errors, endpoints or beans
 * @param initial the channel's current state, sent right after subscribing; otherwise an update
 *                (metrics: one snapshot, or the history when initial; traces and events: the new
 *                ones; the other channels: their whole current state)
 */
public record LiveMessage(String channel, boolean initial, Object data) {}
