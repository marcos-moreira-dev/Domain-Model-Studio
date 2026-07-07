package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Conserva la topología de contenedores UML aunque un ancestro no tenga clases
 * directas visibles.
 *
 * <p>La política interpreta {@link UmlModuleGroup#path()} como una ruta de
 * package/carpeta. Un módulo visible arrastra sus contenedores ancestro, pero
 * nunca incorpora ramas hermanas no relacionadas. El orden original se
 * preserva para mantener determinismo entre niveles de zoom.</p>
 */
public final class UmlClassModuleTopologyPolicy {

    /** Devuelve semillas visibles más sus ancestros estructurales. */
    public List<UmlModuleGroup> retainTopology(List<UmlModuleGroup> candidates, Set<String> seedModuleIds) {
        List<UmlModuleGroup> safeModules = List.copyOf(candidates == null ? List.of() : candidates);
        Set<String> safeSeeds = normalizeIds(seedModuleIds);
        if (safeModules.isEmpty() || safeSeeds.isEmpty()) {
            return List.of();
        }
        Map<String, ModulePath> paths = indexedPaths(safeModules);
        LinkedHashSet<String> retainedIds = new LinkedHashSet<>();
        for (String seedId : safeSeeds) {
            ModulePath seed = paths.get(seedId);
            if (seed == null) {
                continue;
            }
            retainedIds.add(seedId);
            safeModules.stream()
                    .map(module -> paths.get(module.id()))
                    .filter(candidate -> candidate != null && candidate.isStrictAncestorOf(seed))
                    .map(ModulePath::moduleId)
                    .forEach(retainedIds::add);
        }
        return safeModules.stream().filter(module -> retainedIds.contains(module.id())).toList();
    }

    /** Cuenta clases del módulo y de todos sus módulos descendientes. */
    public int classCountIncludingDescendants(
            String moduleId,
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes
    ) {
        String normalizedId = normalize(moduleId);
        if (normalizedId.isBlank()) {
            return 0;
        }
        List<UmlModuleGroup> safeModules = List.copyOf(modules == null ? List.of() : modules);
        Map<String, ModulePath> paths = indexedPaths(safeModules);
        ModulePath root = paths.get(normalizedId);
        if (root == null) {
            return (int) List.copyOf(classes == null ? List.of() : classes).stream()
                    .filter(node -> normalizedId.equals(node.moduleId()))
                    .count();
        }
        LinkedHashSet<String> included = new LinkedHashSet<>();
        included.add(normalizedId);
        paths.values().stream()
                .filter(candidate -> root.isStrictAncestorOf(candidate))
                .map(ModulePath::moduleId)
                .forEach(included::add);
        return (int) List.copyOf(classes == null ? List.of() : classes).stream()
                .filter(node -> included.contains(node.moduleId()))
                .count();
    }

    /** Cuenta agregados de módulo que realmente resumen al menos una clase. */
    public int summarizedModuleCount(
            Set<String> collapsedModuleIds,
            List<UmlModuleGroup> modules,
            List<UmlClassNode> classes
    ) {
        Set<String> collapsed = normalizeIds(collapsedModuleIds);
        Set<String> modulesWithDirectClasses = List.copyOf(classes == null ? List.of() : classes).stream()
                .map(UmlClassNode::moduleId).collect(java.util.stream.Collectors.toSet());
        return (int) collapsed.stream().filter(modulesWithDirectClasses::contains).count();
    }

    private static Map<String, ModulePath> indexedPaths(List<UmlModuleGroup> modules) {
        LinkedHashMap<String, ModulePath> result = new LinkedHashMap<>();
        for (UmlModuleGroup module : modules) {
            result.put(module.id(), ModulePath.from(module));
        }
        return result;
    }

    private static Set<String> normalizeIds(Set<String> values) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (values != null) {
            values.stream().map(UmlClassModuleTopologyPolicy::normalize)
                    .filter(value -> !value.isBlank()).forEach(result::add);
        }
        return result;
    }

    private static String sourceRoot(UmlModuleGroup module) {
        String notes = normalize(module.notes());
        String lower = notes.toLowerCase(Locale.ROOT);
        int marker = lower.indexOf("source root:");
        if (marker < 0) {
            return "";
        }
        String value = notes.substring(marker + "source root:".length());
        int separator = value.indexOf('|');
        return normalize(separator < 0 ? value : value.substring(0, separator));
    }

    private static List<String> pathSegments(UmlModuleGroup module) {
        String raw = normalize(module.path());
        if (raw.isBlank()) {
            return List.of();
        }
        String normalized = raw.replace('\\', '/');
        String[] pieces = normalized.split("[/.]+");
        ArrayList<String> result = new ArrayList<>();
        for (String piece : pieces) {
            String segment = normalize(piece);
            if (!segment.isBlank()) {
                result.add(segment.toLowerCase(Locale.ROOT));
            }
        }
        return List.copyOf(result);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    private record ModulePath(String moduleId, String sourceRoot, List<String> segments) {
        static ModulePath from(UmlModuleGroup module) {
            return new ModulePath(module.id(), UmlClassModuleTopologyPolicy.sourceRoot(module), pathSegments(module));
        }

        boolean isStrictAncestorOf(ModulePath other) {
            if (other == null || segments.isEmpty() || segments.size() >= other.segments.size()) {
                return false;
            }
            if (!sourceRoot.isBlank() && !other.sourceRoot.isBlank() && !sourceRoot.equals(other.sourceRoot)) {
                return false;
            }
            for (int index = 0; index < segments.size(); index++) {
                if (!segments.get(index).equals(other.segments.get(index))) {
                    return false;
                }
            }
            return true;
        }
    }
}
