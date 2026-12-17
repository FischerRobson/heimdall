package com.fischer.heimdall.connections.detect;







import java.util.HashMap;
import java.util.Map;

final class UniqueNames {
    private final Map<String, Integer> seen = new HashMap<>();

    String of(String name) {
        int count = seen.merge(name, 1, Integer::sum);
        return count == 1 ? name : name + " (" + count + ")";
    }
}
