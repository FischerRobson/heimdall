package com.fischer.heimdall.spring;

import com.fischer.heimdall.beans.MethodStatsTable;
import com.fischer.heimdall.endpoints.EndpointStatsTable;
import com.fischer.heimdall.history.SnapshotHistory;
import com.fischer.heimdall.jvm.JvmSources;
import com.fischer.heimdall.metrics.ContainerLimitsReader;
import com.fischer.heimdall.metrics.JvmMetricsReader;
import com.fischer.heimdall.metrics.ThreadCpuSampler;
import com.fischer.heimdall.threads.ThreadDump;
import com.fischer.heimdall.threads.ThreadDumps;
import com.fischer.heimdall.tracing.TraceStore;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Optional;

/** What Heimdall keeps in this application: heimdall-common's tables, configured. */
public class HeimdallState {

    static final int DUMPS_KEPT = 10;

    final JvmMetricsReader metrics = new JvmMetricsReader(JvmSources.LOCAL, new ThreadCpuSampler(), new ContainerLimitsReader());
    final SnapshotHistory history = new SnapshotHistory();
    final TraceStore traces = new TraceStore();
    final EndpointStatsTable endpoints = new EndpointStatsTable();
    final MethodStatsTable methods = new MethodStatsTable();
    final ThreadDumps threadDumps = new ThreadDumps();
    private final Deque<ThreadDump> dumps = new ArrayDeque<>();

    HeimdallState(HeimdallProperties properties) {
        history.configure(properties.getHistory().getLimit(), properties.getHistory().getLongLimit());
        traces.configure(properties.getTraces().getLimit(), properties.getTraces().getMaxSize().toBytes());
        methods.configure(properties.getMonitor().getSlowThreshold(), properties.getMonitor().getErrorRateThreshold());
        threadDumps.setMaxStackDepth(properties.getThreaddump().getMaxDepth());
    }

    synchronized ThreadDump captureDump() {
        ThreadDump dump = threadDumps.dump();
        dumps.addFirst(dump);
        while (dumps.size() > DUMPS_KEPT) dumps.removeLast();
        return dump;
    }

    synchronized List<ThreadDump> dumps() {
        return new ArrayList<>(dumps);
    }

    synchronized Optional<ThreadDump> dump(String id) {
        return dumps.stream().filter(d -> d.getId().equals(id)).findFirst();
    }
}
