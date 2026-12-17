package com.fischer.heimdall.quarkus.deployment;

import io.quarkus.builder.item.SimpleBuildItem;

import java.util.Map;

/** The route templates the build found, for the Dev UI's numbers. */
public final class RouteTemplatesBuildItem extends SimpleBuildItem {

    private final Map<String, String> templates;

    public RouteTemplatesBuildItem(Map<String, String> templates) {
        this.templates = Map.copyOf(templates);
    }

    public Map<String, String> templates() {
        return templates;
    }

    public int count() {
        return (int) templates.values().stream().distinct().count();
    }
}
