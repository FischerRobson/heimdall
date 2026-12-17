package com.fischer.heimdall.profiling;







import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class FlameNode {
    final String name;
    long value;
    private Map<String, FlameNode> children;

    FlameNode(String name) {
        this.name = name;
    }

    FlameNode child(String frame) {
        if (children == null) children = new HashMap<>();
        return children.get(frame);
    }

    FlameNode addChild(String frame) {
        if (children == null) children = new HashMap<>();
        return children.computeIfAbsent(frame, FlameNode::new);
    }

    View view(long minValue) {
        List<View> kids = new ArrayList<>();
        if (children != null) {
            for (FlameNode child : children.values()) {
                if (child.value >= minValue) kids.add(child.view(minValue));
            }
            kids.sort(Comparator.comparingLong(View::value).reversed());
        }
        return new View(name, value, kids);
    }

    public record View(String name, long value, List<View> children) {}
}
