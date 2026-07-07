package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassKind;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassRelation;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlRelationKind;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Detecta puntos de entrada y raíces estructurales para el prototipo de layout UML semántico. */
final class UmlClassSemanticRootPolicy {

    List<String> roots(List<UmlClassNode> classes, List<UmlClassRelation> relations) {
        List<UmlClassNode> safeClasses = classes == null ? List.of() : classes;
        List<UmlClassRelation> safeRelations = relations == null ? List.of() : relations;
        if (safeClasses.isEmpty()) {
            return List.of();
        }
        Map<String, UmlClassNode> byId = new HashMap<>();
        Map<String, Integer> originalIndex = new HashMap<>();
        for (int index = 0; index < safeClasses.size(); index++) {
            UmlClassNode node = safeClasses.get(index);
            byId.put(node.id(), node);
            originalIndex.put(node.id(), index);
        }

        Comparator<UmlClassNode> semanticOrder = Comparator
                .comparingInt(this::semanticRank)
                .thenComparing(node -> normalize(node.packageName()))
                .thenComparing(node -> normalize(node.displayName()))
                .thenComparingInt(node -> originalIndex.getOrDefault(node.id(), Integer.MAX_VALUE));

        LinkedHashSet<String> roots = new LinkedHashSet<>();
        safeClasses.stream()
                .filter(this::explicitEntryPoint)
                .sorted(semanticOrder)
                .map(UmlClassNode::id)
                .forEach(roots::add);

        Map<String, Integer> incoming = new HashMap<>();
        safeClasses.forEach(node -> incoming.put(node.id(), 0));
        for (UmlClassRelation relation : safeRelations) {
            if (!flowRelation(relation) || !byId.containsKey(relation.sourceClassId())
                    || !byId.containsKey(relation.targetClassId())
                    || relation.sourceClassId().equals(relation.targetClassId())) {
                continue;
            }
            incoming.merge(relation.targetClassId(), 1, Integer::sum);
        }
        safeClasses.stream()
                .filter(node -> incoming.getOrDefault(node.id(), 0) == 0)
                .sorted(semanticOrder)
                .map(UmlClassNode::id)
                .forEach(roots::add);

        if (roots.isEmpty()) {
            safeClasses.stream().sorted(semanticOrder).findFirst().map(UmlClassNode::id).ifPresent(roots::add);
        }
        return List.copyOf(roots);
    }

    int semanticRank(UmlClassNode node) {
        UmlClassKind kind = node == null || node.kind() == null ? UmlClassKind.CLASS : node.kind();
        if (kind == UmlClassKind.CONTROLLER) return 0;
        if (kind == UmlClassKind.COMPONENT) return 5;
        if (looksLikeEntryPoint(node)) return 8;
        if (kind == UmlClassKind.SERVICE) return 20;
        if (kind == UmlClassKind.REPOSITORY) return 30;
        if (kind == UmlClassKind.DTO) return 40;
        if (kind == UmlClassKind.INTERFACE) return 50;
        if (kind == UmlClassKind.ABSTRACT_CLASS) return 55;
        if (kind == UmlClassKind.RECORD) return 60;
        if (kind == UmlClassKind.ENUM) return 70;
        return 45;
    }

    boolean flowRelation(UmlClassRelation relation) {
        UmlRelationKind kind = relation == null ? null : relation.kind();
        return kind == UmlRelationKind.DEPENDENCY
                || kind == UmlRelationKind.ASSOCIATION
                || kind == UmlRelationKind.COMPOSITION
                || kind == UmlRelationKind.AGGREGATION;
    }

    private boolean explicitEntryPoint(UmlClassNode node) {
        if (node == null) return false;
        UmlClassKind kind = node.kind() == null ? UmlClassKind.CLASS : node.kind();
        return kind == UmlClassKind.CONTROLLER || kind == UmlClassKind.COMPONENT || looksLikeEntryPoint(node);
    }

    private boolean looksLikeEntryPoint(UmlClassNode node) {
        String text = String.join(" ",
                normalize(node.displayName()), normalize(node.packageName()),
                normalize(node.responsibility()), normalize(node.description()), normalize(node.notes()))
                .toLowerCase(Locale.ROOT);
        return containsAny(text, Set.of(
                "entrypoint", "entry point", "bootstrap", "application", " main", "router",
                "endpoint", "restcontroller", "api controller", "http handler", "command handler"));
    }

    private static boolean containsAny(String text, Set<String> terms) {
        for (String term : terms) {
            if (text.contains(term)) return true;
        }
        return false;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }
}
