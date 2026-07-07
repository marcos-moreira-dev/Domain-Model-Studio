package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Proyección dirigida común usada por recorrido semántico, SCC y condensación. */
final class UmlClassSemanticDirectedGraph {
    private final Map<String, UmlClassNode> nodesById;
    private final Map<String, List<String>> outgoingById;
    private final Set<String> selfLoopNodeIds;
    private final Comparator<String> nodeOrder;

    private UmlClassSemanticDirectedGraph(
            Map<String, UmlClassNode> nodesById,
            Map<String, List<String>> outgoingById,
            Set<String> selfLoopNodeIds,
            Comparator<String> nodeOrder
    ) {
        this.nodesById = Map.copyOf(nodesById);
        this.outgoingById = Map.copyOf(outgoingById);
        this.selfLoopNodeIds = Set.copyOf(selfLoopNodeIds);
        this.nodeOrder = nodeOrder;
    }

    static UmlClassSemanticDirectedGraph from(List<UmlClassNode> classes, List<UmlClassRelation> relations) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        LinkedHashMap<String, UmlClassNode> nodes = new LinkedHashMap<>();
        for (UmlClassNode node : safeClasses) {
            if (node != null && node.id() != null && !node.id().isBlank()) nodes.putIfAbsent(node.id(), node);
        }
        Comparator<String> order = Comparator
                .comparing((String id) -> normalize(nodes.get(id).packageName()))
                .thenComparing(id -> normalize(nodes.get(id).displayName()))
                .thenComparing(id -> id == null ? "" : id);
        LinkedHashMap<String, LinkedHashSet<String>> raw = new LinkedHashMap<>();
        nodes.keySet().stream().sorted(order).forEach(id -> raw.put(id, new LinkedHashSet<>()));
        LinkedHashSet<String> selfLoops = new LinkedHashSet<>();
        for (UmlClassRelation relation : safeRelations) {
            DirectedEdge edge = directedEdge(relation);
            if (edge == null || !nodes.containsKey(edge.source()) || !nodes.containsKey(edge.target())) continue;
            if (edge.source().equals(edge.target())) {
                selfLoops.add(edge.source());
                continue;
            }
            raw.get(edge.source()).add(edge.target());
        }
        LinkedHashMap<String, List<String>> outgoing = new LinkedHashMap<>();
        raw.forEach((id, targets) -> outgoing.put(id, targets.stream().sorted(order).toList()));
        return new UmlClassSemanticDirectedGraph(nodes, outgoing, selfLoops, order);
    }

    List<String> nodeIds() { return nodesById.keySet().stream().sorted(nodeOrder).toList(); }
    List<String> outgoing(String id) { return outgoingById.getOrDefault(id, List.of()); }
    boolean hasSelfLoop(String id) { return selfLoopNodeIds.contains(id); }
    UmlClassNode node(String id) { return nodesById.get(id); }
    Comparator<String> nodeOrder() { return nodeOrder; }

    private static DirectedEdge directedEdge(UmlClassRelation relation) {
        if (relation == null || relation.kind() == null) return null;
        UmlRelationKind kind = relation.kind();
        if (kind == UmlRelationKind.DEPENDENCY || kind == UmlRelationKind.ASSOCIATION
                || kind == UmlRelationKind.COMPOSITION || kind == UmlRelationKind.AGGREGATION) {
            return new DirectedEdge(relation.sourceClassId(), relation.targetClassId());
        }
        if (kind == UmlRelationKind.INHERITANCE || kind == UmlRelationKind.IMPLEMENTATION) {
            return new DirectedEdge(relation.targetClassId(), relation.sourceClassId());
        }
        return null;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }

    private record DirectedEdge(String source, String target) {
    }
}
