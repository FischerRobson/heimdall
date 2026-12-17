package com.fischer.heimdall.alerts;







import java.util.Map;

public interface AlertSource {
    AlertRule rule();

    Map<String, Double> readings();
}
