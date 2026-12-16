package com.fischer.heimdall.stats;

import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.*;

class RateWindowTest {

    private final AtomicLong now = new AtomicLong(1_000_000);
    private final RateWindow window = new RateWindow(now::get);

    @Test
    void emptyWindow() {
        assertEquals(new RateWindow.Rate(0, 0, 0, 0), window.rate());
    }

    @Test
    void ratePerSecondOverWhatHasElapsed() {
        for (int s = 0; s < 10; s++) {
            for (int i = 0; i < 5; i++) window.record(false);
            if (s < 9) now.incrementAndGet();
        }
        RateWindow.Rate rate = window.rate();
        assertEquals(50, rate.calls());
        assertEquals(5.0, rate.perSecond());
    }

    @Test
    void errorRateInPercent() {
        for (int i = 0; i < 9; i++) window.record(false);
        window.record(true);
        RateWindow.Rate rate = window.rate();
        assertEquals(1, rate.errors());
        assertEquals(10.0, rate.errorRatePct());
    }

    @Test
    void oldSecondsLeaveTheWindow() {
        window.record(true);
        now.addAndGet(30);
        window.record(false);
        assertEquals(2, window.rate().calls());

        now.addAndGet(31);   // the first call is now 61 s old
        RateWindow.Rate rate = window.rate();
        assertEquals(1, rate.calls());
        assertEquals(0, rate.errors());

        now.addAndGet(60);
        assertEquals(0, window.rate().calls());
    }

    @Test
    void aReusedSlotStartsFromZero() {
        window.record(true);
        now.addAndGet(60);   // same slot, a minute later
        window.record(false);
        RateWindow.Rate rate = window.rate();
        assertEquals(1, rate.calls());
        assertEquals(0, rate.errors());
    }
}
