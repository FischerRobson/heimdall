package com.fischer.heimdall.alerts;

import java.util.Map;

/**
 * Readings an optional module feeds to one alert rule, read with each collection
 * (heimdall-health: 1 for each check that is DOWN, 0 when UP). Must be quick: it runs on
 * the collector's thread, so it returns what the module already has, never does I/O.
 */
public interface AlertSource {

    AlertRule rule();

    /** Subject (e.g. the check's name) to value; compared with the rule's threshold. */
    Map<String, Double> readings();
}
