package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Mantiene la proximidad visual por package y evita que dependencias transversales
 * conviertan un módulo completo en una única subgráfica enorme.
 */
final class UmlClassPackageComponentPolicy {

    private final UmlClassWeaklyConnectedComponentsPolicy weakComponents =
            new UmlClassWeaklyConnectedComponentsPolicy();

    List<UmlClassDisconnectedComponent> analyze(
            List<UmlClassNode> classes,
            List<UmlClassRelation> relations
    ) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        if (safeClasses.isEmpty()) return List.of();

        Map<String, List<UmlClassNode>> byPackage = new LinkedHashMap<>();
        safeClasses.stream()
                .sorted(nodeOrder())
                .forEach(node -> byPackage
                        .computeIfAbsent(packageKey(node), ignored -> new ArrayList<>())
                        .add(node));

        ArrayList<UmlClassDisconnectedComponent> result = new ArrayList<>();
        int packageIndex = 0;
        for (Map.Entry<String, List<UmlClassNode>> entry : byPackage.entrySet()) {
            Set<String> ids = entry.getValue().stream()
                    .map(UmlClassNode::id)
                    .collect(java.util.stream.Collectors.toCollection(LinkedHashSet::new));
            List<UmlClassRelation> internalRelations = safeRelations.stream()
                    .filter(relation -> relation != null)
                    .filter(relation -> ids.contains(relation.sourceClassId()))
                    .filter(relation -> ids.contains(relation.targetClassId()))
                    .toList();
            List<UmlClassDisconnectedComponent> local = weakComponents.analyze(entry.getValue(), internalRelations);
            for (int componentIndex = 0; componentIndex < local.size(); componentIndex++) {
                UmlClassDisconnectedComponent component = local.get(componentIndex);
                result.add(new UmlClassDisconnectedComponent(
                        componentId(entry.getKey(), packageIndex, componentIndex, component.classIds()),
                        component.classIds(),
                        component.internalRelationCount()));
            }
            packageIndex++;
        }
        return List.copyOf(result);
    }

    private static Comparator<UmlClassNode> nodeOrder() {
        return Comparator
                .comparing(UmlClassPackageComponentPolicy::packageKey)
                .thenComparing(node -> normalize(node.displayName()))
                .thenComparing(UmlClassNode::id);
    }

    private static String componentId(
            String packageKey,
            int packageIndex,
            int componentIndex,
            List<String> classIds
    ) {
        String anchor = classIds == null || classIds.isEmpty() ? "empty" : classIds.get(0);
        return "pkg-" + packageIndex + "-" + componentIndex + "-"
                + Integer.toUnsignedString((packageKey + "|" + anchor).hashCode(), 36);
    }

    private static String packageKey(UmlClassNode node) {
        return normalize(node == null ? "" : node.packageName()).toLowerCase(Locale.ROOT);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
