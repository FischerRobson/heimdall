package com.fischer.heimdall.quarkus.deployment;

import io.quarkus.builder.item.SimpleBuildItem;

public final class BeanGraphBuildItem extends SimpleBuildItem {
    private final int nodes;
    private final int edges;

    public BeanGraphBuildItem(int nodes, int edges) {
        this.nodes = nodes;
        this.edges = edges;
    }

    public int nodes() {
        return nodes;
    }

    public int edges() {
        return edges;
    }
}
