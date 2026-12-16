package com.fischer.heimdall.history;

import com.fischer.heimdall.metrics.Metrics;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class MetricsHistoryTest {

    @Test
    void keepsTheNewestSnapshotsUpToTheLimit() {
        MetricsHistory history = new MetricsHistory();
        history.limit = 2;

        MetricsSnapshot a = new MetricsSnapshot(new Metrics());
        MetricsSnapshot b = new MetricsSnapshot(new Metrics());
        MetricsSnapshot c = new MetricsSnapshot(new Metrics());
        history.add(a);
        history.add(b);
        history.add(c);

        assertEquals(2, history.getAll().size());
        assertSame(c, history.getAll().get(1));
    }

    @Test
    void aLimitOfZeroStillKeepsTheLatestSnapshot() {
        MetricsHistory history = new MetricsHistory();
        history.limit = 0;

        MetricsSnapshot latest = new MetricsSnapshot(new Metrics());
        history.add(new MetricsSnapshot(new Metrics()));
        history.add(latest);

        assertEquals(1, history.getAll().size());
        assertSame(latest, history.getAll().get(0));
    }
}
