package com.fischer.heimdall.hub;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.Map;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class InstanceSummary {
    private final String name;
    private final String url;
    private final String source;
    private final Map<String, String> labels;
    private final String status;
    private final String error;
    private final Long checkedAt;
    private final Double heapPct;
    private final Double cpuPct;
    private final Integer threads;
    private final String uptime;
    private final String version;
    private final Double requestsPerSecond;
    private final Double worstP95Ms;
    private final String worstEndpoint;
    private final Double errorRatePct;
    private final Integer firingAlerts;
}
