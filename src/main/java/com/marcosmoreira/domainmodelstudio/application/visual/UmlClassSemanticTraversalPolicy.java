package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Recorre el grafo UML desde raíces semánticas sin imponer todavía un layout jerárquico definitivo. */
final class UmlClassSemanticTraversalPolicy {
    private final UmlClassSemanticRootPolicy rootPolicy = new UmlClassSemanticRootPolicy();

    Traversal traverse(List<UmlClassNode> classes, List<UmlClassRelation> relations) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        if (safeClasses.isEmpty()) {
            return new Traversal(List.of(), Map.of(), List.of());
        }
        Map<String, UmlClassNode> byId = new LinkedHashMap<>();
        Map<String, Integer> originalIndex = new HashMap<>();
        for (int index = 0; index < safeClasses.size(); index++) {
            UmlClassNode node = safeClasses.get(index);
            byId.put(node.id(), node);
            originalIndex.put(node.id(), index);
        }
        Comparator<String> nodeOrder = Comparator
                .comparingInt((String id) -> rootPolicy.semanticRank(byId.get(id)))
                .thenComparing(id -> normalize(byId.get(id).packageName()))
                .thenComparing(id -> normalize(byId.get(id).displayName()))
                .thenComparingInt(id -> originalIndex.getOrDefault(id, Integer.MAX_VALUE));

        Map<String, Set<String>> outgoing = new LinkedHashMap<>();
        byId.keySet().forEach(id -> outgoing.put(id, new LinkedHashSet<>()));
        for (UmlClassRelation relation : safeRelations) {
            if (!byId.containsKey(relation.sourceClassId()) || !byId.containsKey(relation.targetClassId())
                    || relation.sourceClassId().equals(relation.targetClassId())) {
                continue;
            }
            if (rootPolicy.flowRelation(relation)) {
                outgoing.get(relation.sourceClassId()).add(relation.targetClassId());
            } else if (hierarchyRelation(relation)) {
                // Las abstracciones son raíces visuales naturales de una jerarquía.
                outgoing.get(relation.targetClassId()).add(relation.sourceClassId());
            }
        }

        List<String> roots = rootPolicy.roots(safeClasses, safeRelations);
        LinkedHashSet<String> visited = new LinkedHashSet<>();
        LinkedHashMap<String, Integer> depthById = new LinkedHashMap<>();
        ArrayList<String> orderedIds = new ArrayList<>();
        for (String root : roots) {
            breadthFirst(root, 0, outgoing, nodeOrder, visited, depthById, orderedIds);
        }
        byId.keySet().stream().filter(id -> !visited.contains(id)).sorted(nodeOrder).forEach(id ->
                breadthFirst(id, 0, outgoing, nodeOrder, visited, depthById, orderedIds));

        List<UmlClassNode> ordered = orderedIds.stream().map(byId::get).toList();
        return new Traversal(ordered, Map.copyOf(depthById), roots);
    }

    private static void breadthFirst(
            String start,
            int startDepth,
            Map<String, Set<String>> outgoing,
            Comparator<String> nodeOrder,
            Set<String> visited,
            Map<String, Integer> depthById,
            List<String> orderedIds
    ) {
        if (start == null || !outgoing.containsKey(start) || visited.contains(start)) return;
        ArrayDeque<NodeAtDepth> queue = new ArrayDeque<>();
        queue.add(new NodeAtDepth(start, startDepth));
        while (!queue.isEmpty()) {
            NodeAtDepth current = queue.removeFirst();
            if (!visited.add(current.id())) continue;
            orderedIds.add(current.id());
            depthById.putIfAbsent(current.id(), current.depth());
            outgoing.getOrDefault(current.id(), Set.of()).stream()
                    .filter(id -> !visited.contains(id))
                    .sorted(nodeOrder)
                    .map(id -> new NodeAtDepth(id, current.depth() + 1))
                    .forEach(queue::addLast);
        }
    }

    private static boolean hierarchyRelation(UmlClassRelation relation) {
        UmlRelationKind kind = relation == null ? null : relation.kind();
        return kind == UmlRelationKind.INHERITANCE || kind == UmlRelationKind.IMPLEMENTATION;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }

    record Traversal(List<UmlClassNode> orderedNodes, Map<String, Integer> depthById, List<String> rootIds) {
        Traversal {
            orderedNodes = List.copyOf(orderedNodes == null ? List.of() : orderedNodes);
            depthById = Map.copyOf(depthById == null ? Map.of() : depthById);
            rootIds = List.copyOf(rootIds == null ? List.of() : rootIds);
        }
    }

    private record NodeAtDepth(String id, int depth) {
    }
}
