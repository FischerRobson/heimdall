package com.fischer.heimdall.connections.detect;

import java.util.HashMap;
import java.util.Map;

/**
 * Hands out connection names that are unique within one detector run: the dashboard
 * identifies cards by name and technology, so two "RabbitMQ" cards collided.
 */
final class UniqueNames {

    private final Map<String, Integer> seen = new HashMap<>();

    /** "RabbitMQ", then "RabbitMQ (2)", "RabbitMQ (3)"... */
    String of(String name) {
        int count = seen.merge(name, 1, Integer::sum);
        return count == 1 ? name : name + " (" + count + ")";
    }
}
