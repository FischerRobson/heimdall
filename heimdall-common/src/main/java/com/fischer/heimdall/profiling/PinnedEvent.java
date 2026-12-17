package com.fischer.heimdall.profiling;







import java.util.List;

public record PinnedEvent(long timestamp, long durationMs, String thread, List<String> stackTrace) {}
