package com.fischer.heimdall.profiling;

import java.util.List;

/** A virtual thread stuck to its carrier thread (synchronized block, native frame...). */
public record PinnedEvent(long timestamp, long durationMs, String thread, List<String> stackTrace) {}
