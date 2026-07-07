package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Detecta componentes débilmente conexas de forma determinista y lineal en V+E. */
public final class UmlClassWeaklyConnectedComponentsPolicy {

    public List<UmlClassDisconnectedComponent> analyze(
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations
    ) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        TreeSet<String> classIds = new TreeSet<>();
        safeClasses.forEach(node -> classIds.add(node.id()));
        if (classIds.isEmpty()) return List.of();

        Map<String, TreeSet<String>> adjacency = new LinkedHashMap<>();
        classIds.forEach(id -> adjacency.put(id, new TreeSet<>()));
        for (UmlClassRelation relation : safeRelations) {
            if (!classIds.contains(relation.sourceClassId()) || !classIds.contains(relation.targetClassId())) continue;
            adjacency.get(relation.sourceClassId()).add(relation.targetClassId());
            adjacency.get(relation.targetClassId()).add(relation.sourceClassId());
        }

        Set<String> visited = new HashSet<>();
        ArrayList<List<String>> rawComponents = new ArrayList<>();
        for (String seed : classIds) {
            if (!visited.add(seed)) continue;
            ArrayDeque<String> pending = new ArrayDeque<>();
            pending.add(seed);
            ArrayList<String> component = new ArrayList<>();
            while (!pending.isEmpty()) {
                String current = pending.removeFirst();
                component.add(current);
                for (String neighbor : adjacency.getOrDefault(current, new TreeSet<>())) {
                    if (visited.add(neighbor)) pending.addLast(neighbor);
                }
            }
            component.sort(String::compareTo);
            rawComponents.add(List.copyOf(component));
        }
        rawComponents.sort(Comparator.comparing(component -> component.get(0)));

        Map<String, Integer> relationCountByFirstClass = relationCounts(rawComponents, safeRelations);
        ArrayList<UmlClassDisconnectedComponent> result = new ArrayList<>();
        for (int index = 0; index < rawComponents.size(); index++) {
            List<String> component = rawComponents.get(index);
            String firstClass = component.get(0);
            result.add(new UmlClassDisconnectedComponent(
                    "cc:%04d:%s".formatted(index, firstClass),
                    component,
                    relationCountByFirstClass.getOrDefault(firstClass, 0)));
        }
        return List.copyOf(result);
    }

    private static Map<String, Integer> relationCounts(
            List<List<String>> components,
            List<UmlClassRelation> relations
    ) {
        Map<String, String> firstClassByMember = new HashMap<>();
        for (List<String> component : components) {
            String firstClass = component.get(0);
            component.forEach(member -> firstClassByMember.put(member, firstClass));
        }
        Map<String, Integer> counts = new HashMap<>();
        for (UmlClassRelation relation : relations) {
            String sourceComponent = firstClassByMember.get(relation.sourceClassId());
            String targetComponent = firstClassByMember.get(relation.targetClassId());
            if (sourceComponent != null && sourceComponent.equals(targetComponent)) {
                counts.merge(sourceComponent, 1, Integer::sum);
            }
        }
        return counts;
    }
}
