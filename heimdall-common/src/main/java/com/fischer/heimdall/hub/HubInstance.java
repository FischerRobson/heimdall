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
public class HubInstance {
    private final String name;
    private final String url;
    private final String token;
    private final String source;
    private final Map<String, String> labels;
}
