package com.fischer.heimdall.hibernate;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class SqlStats {
    private final String sql;
    private final long count;
    private final long timed;
    private final double avgMs;
    private final double maxMs;
    private final double totalMs;
}
