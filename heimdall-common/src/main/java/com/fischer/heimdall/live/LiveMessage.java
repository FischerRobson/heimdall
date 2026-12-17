package com.fischer.heimdall.live;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.ToString;

@Getter
@AllArgsConstructor
@EqualsAndHashCode
@ToString
public class LiveMessage {
    private final String channel;
    private final boolean initial;
    private final Object data;
}
