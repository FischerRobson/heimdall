package com.fischer.heimdall.live;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class SubscribeRequest {
    private List<String> subscribe;
}
