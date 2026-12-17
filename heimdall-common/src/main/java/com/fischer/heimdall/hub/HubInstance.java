package com.fischer.heimdall.hub;

import java.util.Map;

/**
 * Another application with Heimdall the hub watches.
 *
 * @param url    its base URL, without /heimdall (http://orders:8080)
 * @param token  its heimdall.auth.token (or read-token), or null
 * @param source config or kubernetes
 * @param labels what the source knows about it (pod, namespace, node...)
 */
public record HubInstance(String name, String url, String token, String source, Map<String, String> labels) {}
