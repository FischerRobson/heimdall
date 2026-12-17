package com.fischer.heimdall.appchecks;







import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

import java.util.List;
import java.util.Map;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class HealthCheckState {
    private final String name;
    private final List<String> kinds;
    private final String status;
    private final Map<String, Object> data;
    private final long since;
}
