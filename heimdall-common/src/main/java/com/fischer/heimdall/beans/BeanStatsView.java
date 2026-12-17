package com.fischer.heimdall.beans;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class BeanStatsView {
    private final String id;
    private final String name;
    private final long calls;
    private final long errors;
    private final double avgMs;
    private final double maxMs;
    private final MethodStats.Health health;
    private final List<MethodStatsView> methods;
}
