package com.fischer.heimdall.events;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class HeimdallEvent {
    private final long seq;
    private final long timestamp;
    private final String type;
    private final String message;
}
