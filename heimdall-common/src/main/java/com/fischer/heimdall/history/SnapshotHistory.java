package com.fischer.heimdall.history;







import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedList;
import java.util.List;

public class SnapshotHistory {
    protected int limit = 60;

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
        synchronized (metricsSnapshotLinkedList) {
            while (metricsSnapshotLinkedList.size() >= Math.max(limit, 1)) {
                metricsSnapshotLinkedList.removeFirst();
            }
            metricsSnapshotLinkedList.add(metricsSnapshot);
            minutes.setLimit(longLimit);
            minutes.add(metricsSnapshot);
        }
    }

    public List<AggregatedSnapshot> getPerMinute() {
        synchronized (metricsSnapshotLinkedList) {
            return minutes.getAll();
        }
    }

    public List<MetricsSnapshot> getAll() {
        synchronized (metricsSnapshotLinkedList) {
            return new ArrayList<>(metricsSnapshotLinkedList);
        }
    }
}
