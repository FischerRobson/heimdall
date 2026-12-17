package com.fischer.heimdall.hub;

import java.util.List;

/** Where the hub's instances come from: configuration, or heimdall-kubernetes' discovery. */
public interface InstanceProvider {

    List<HubInstance> instances();
}
