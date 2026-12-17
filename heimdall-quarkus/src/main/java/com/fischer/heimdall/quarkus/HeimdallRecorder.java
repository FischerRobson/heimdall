package com.fischer.heimdall.quarkus;

import com.fischer.heimdall.beans.BeanEdge;
import com.fischer.heimdall.beans.BeanGraph;
import com.fischer.heimdall.beans.BeanNode;
import com.fischer.heimdall.beans.BeansService;
import com.fischer.heimdall.endpoints.RouteTemplates;
import io.quarkus.runtime.annotations.Recorder;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Hands what the build worked out to Heimdall's runtime. */
@Recorder
public class HeimdallRecorder {

    public void routeTemplates(Map<String, String> templates) {
        RouteTemplates.preset(templates);
    }

    /**
     * @param nodes id, simple name, scope, then the bean types
     * @param edges "from" and "to" bean ids
     */
    public void beanGraph(List<List<String>> nodes, List<List<String>> edges) {
        List<BeanNode> beanNodes = new ArrayList<>();
        for (List<String> n : nodes) {
            beanNodes.add(new BeanNode(n.get(0), n.get(1), n.get(0), n.get(2), List.copyOf(n.subList(3, n.size()))));
        }
        Set<BeanEdge> beanEdges = new LinkedHashSet<>();
        for (List<String> e : edges) beanEdges.add(new BeanEdge(e.get(0), e.get(1)));
        BeansService.preset(new BeanGraph(beanNodes, beanEdges));
    }
}
