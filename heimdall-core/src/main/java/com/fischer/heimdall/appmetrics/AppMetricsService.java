package com.fischer.heimdall.appmetrics;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.DistributionSummary;
import io.micrometer.core.instrument.FunctionCounter;
import io.micrometer.core.instrument.FunctionTimer;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.LongTaskTimer;
import io.micrometer.core.instrument.Measurement;
import io.micrometer.core.instrument.Meter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tag;
import io.micrometer.core.instrument.TimeGauge;
import io.micrometer.core.instrument.Timer;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Instance;
import jakarta.ws.rs.NotFoundException;
import lombok.RequiredArgsConstructor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.TimeUnit;

@ApplicationScoped
@RequiredArgsConstructor
public class AppMetricsService {
    private final Instance<MeterRegistry> registries;

    public Map<String, Object> list() {
        MeterRegistry registry = registry();
        if (registry == null) return Map.of("available", false, "meters", List.of());
        List<MeterInfo> meters = new ArrayList<>();
        for (Meter meter : registry.getMeters()) {
            Meter.Id id = meter.getId();
            meters.add(new MeterInfo(id.getName(), type(meter), unit(meter), id.getDescription(), tags(id)));
        }
        meters.sort(Comparator.comparing(MeterInfo::getName).thenComparing(m -> m.getTags().toString()));
        return Map.of("available", true, "meters", meters);
    }

    public List<MeterValue> values(String name, List<String> tagParams) {
        MeterRegistry registry = registry();
        if (registry == null || name == null || name.isBlank()) throw new NotFoundException();
        Map<String, String> wanted = new TreeMap<>();
        for (String param : tagParams == null ? List.<String>of() : tagParams) {
            int colon = param.indexOf(':');
            if (colon <= 0) throw new IllegalArgumentException("tag must be key:value");
            wanted.put(param.substring(0, colon), param.substring(colon + 1));
        }
        List<MeterValue> values = new ArrayList<>();
        for (Meter meter : registry.find(name).meters()) {
            Map<String, String> tags = tags(meter.getId());
            if (!tags.entrySet().containsAll(wanted.entrySet())) continue;
            values.add(new MeterValue(name, type(meter), unit(meter), tags, read(meter)));
        }
        if (values.isEmpty()) throw new NotFoundException();
        values.sort(Comparator.comparingInt(v -> v.getTags().size()));
        return values;
    }

    private MeterRegistry registry() {
        return registries != null && registries.isResolvable() ? registries.get() : null;
    }

    static Map<String, Double> read(Meter meter) {
        Map<String, Double> values = new LinkedHashMap<>();
        switch (meter) {
            case TimeGauge g -> values.put("value", g.value(TimeUnit.MILLISECONDS));
            case Gauge g -> values.put("value", g.value());
            case Counter c -> values.put("count", c.count());
            case FunctionCounter c -> values.put("count", c.count());
            case Timer t -> {
                values.put("count", (double) t.count());
                values.put("totalMs", t.totalTime(TimeUnit.MILLISECONDS));
                values.put("maxMs", t.max(TimeUnit.MILLISECONDS));
            }
            case FunctionTimer t -> {
                values.put("count", t.count());
                values.put("totalMs", t.totalTime(TimeUnit.MILLISECONDS));
            }
            case LongTaskTimer t -> {
                values.put("active", (double) t.activeTasks());
                values.put("durationMs", t.duration(TimeUnit.MILLISECONDS));
                values.put("maxMs", t.max(TimeUnit.MILLISECONDS));
            }
            case DistributionSummary s -> {
                values.put("count", (double) s.count());
                values.put("total", s.totalAmount());
                values.put("max", s.max());
            }
            default -> {
                for (Measurement m : meter.measure()) {
                    values.put(m.getStatistic().getTagValueRepresentation(), m.getValue());
                }
            }
        }
        values.replaceAll((k, v) -> Double.isFinite(v) ? v : null);
        return values;
    }

    private static String type(Meter meter) {
        return switch (meter) {
            case TimeGauge ignored -> "gauge";
            case Gauge ignored -> "gauge";
            case Counter ignored -> "counter";
            case FunctionCounter ignored -> "counter";
            case Timer ignored -> "timer";
            case FunctionTimer ignored -> "timer";
            case LongTaskTimer ignored -> "long-task-timer";
            case DistributionSummary ignored -> "summary";
            default -> meter.getId().getType().name().toLowerCase();
        };
    }

    private static String unit(Meter meter) {
        if (meter instanceof Timer || meter instanceof FunctionTimer || meter instanceof LongTaskTimer
                || meter instanceof TimeGauge) {
            return "ms";
        }
        return meter.getId().getBaseUnit();
    }

    private static Map<String, String> tags(Meter.Id id) {
        Map<String, String> tags = new TreeMap<>();
        for (Tag tag : id.getTagsAsIterable()) tags.put(tag.getKey(), tag.getValue());
        return tags;
    }
}
