package com.fischer.heimdall.history;


import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

/** The recent snapshots and a per-minute aggregate. heimdall-core's MetricsHistory is this as a bean. */
public class SnapshotHistory {

    // heimdall.history.limit
    protected int limit = 60;

    // minutes kept in the long, per-minute history (default: one hour)
    protected int longLimit = 60;

    public synchronized void configure(int limit, int longLimit) {
        this.limit = limit;
        this.longLimit = longLimit;
    }

    private final MinuteAggregator minutes = new MinuteAggregator(60);

    private final List<MetricsSnapshot> metricsSnapshotLinkedList;

    public SnapshotHistory() {
        this.metricsSnapshotLinkedList = Collections.synchronizedList(new LinkedList<>());
    }

    public void add(MetricsSnapshot metricsSnapshot) {
        // the size check and the removal must be one step; at least one snapshot is kept,
        // since with a limit of 0 removeFirst() threw on an empty list on every collection
        synchronized (metricsSnapshotLinkedList) {
            while (metricsSnapshotLinkedList.size() >= Math.max(limit, 1)) {
                metricsSnapshotLinkedList.removeFirst();
            }
            metricsSnapshotLinkedList.add(metricsSnapshot);
            minutes.setLimit(longLimit);
            minutes.add(metricsSnapshot);
        }
    }

    /** One entry per minute, oldest first, up to heimdall.history.long-limit minutes. */
    public List<AggregatedSnapshot> getPerMinute() {
        synchronized (metricsSnapshotLinkedList) {
            return minutes.getAll();
        }
    }

    public List<MetricsSnapshot> getAll() {
        // Collections.synchronizedList only makes individual calls atomic — iterating it
        // (which is exactly what happens when this gets serialized) still needs external
        // synchronization to be safe against a concurrent add()/removeFirst() from the
        // scheduler thread. Return a snapshot copy instead of the live list.
        synchronized (metricsSnapshotLinkedList) {
            return new ArrayList<>(metricsSnapshotLinkedList);
        }
    }

}
