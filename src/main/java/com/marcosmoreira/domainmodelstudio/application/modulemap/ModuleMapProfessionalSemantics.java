package com.marcosmoreira.domainmodelstudio.application.modulemap;

import com.marcosmoreira.domainmodelstudio.domain.modulemap.DependencyKind;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleDependency;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleKind;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleMapDocument;
import com.marcosmoreira.domainmodelstudio.domain.modulemap.ModuleNode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Reglas profesionales del mapa de módulos.
 *
 * <p>No intenta imponer una arquitectura única; solo protege contratos de lectura que suelen
 * romperse cuando un mapa de módulos se vuelve una telaraña: dirección de dependencia,
 * ciclos, módulos transversales y límites entre contención y uso real.</p>
 */
public final class ModuleMapProfessionalSemantics {

    public static final String DEPENDENCY_DIRECTION_LEGEND = "A -> B significa: A depende de B / A usa B.";

    public List<String> warnings(ModuleMapDocument document) {
        Objects.requireNonNull(document, "document");
        ArrayList<String> warnings = new ArrayList<>();
        warnings.addAll(warnAboutAmbiguousNotes(document));
        warnings.addAll(warnAboutParentChildDependencies(document));
        warnings.addAll(warnAboutCycles(document));
        warnings.addAll(warnAboutDenseSharedModules(document));
        warnings.addAll(warnAboutUnderdescribedDependencies(document));
        return warnings;
    }

    public String legendMarkdown() {
        return "- " + DEPENDENCY_DIRECTION_LEGEND + "\n"
                + "- La relación padre-hijo se representa como contención; no debe duplicarse como dependencia funcional.\n"
                + "- Los módulos transversales como Compartido, Identidad o Seguridad deben explicarse cuando concentran muchas dependencias.\n";
    }

    private List<String> warnAboutAmbiguousNotes(ModuleMapDocument document) {
        if (containsDirectionLegend(document.notes())) {
            return List.of();
        }
        return List.of("El mapa no declara leyenda de dirección; usar: " + DEPENDENCY_DIRECTION_LEGEND);
    }

    private List<String> warnAboutParentChildDependencies(ModuleMapDocument document) {
        ArrayList<String> warnings = new ArrayList<>();
        Map<String, ModuleNode> modules = moduleIndex(document);
        for (ModuleDependency dependency : document.dependencies()) {
            ModuleNode source = modules.get(dependency.sourceModuleId());
            ModuleNode target = modules.get(dependency.targetModuleId());
            if (source == null || target == null) {
                continue;
            }
            if (source.parentId().equals(target.id()) || target.parentId().equals(source.id())) {
                warnings.add("La dependencia '" + dependency.id() + "' conecta padre-hijo; para jerarquía usa contención, no dependencia funcional.");
            }
        }
        return warnings;
    }

    private List<String> warnAboutCycles(ModuleMapDocument document) {
        Map<String, Set<String>> graph = new LinkedHashMap<>();
        for (ModuleNode module : document.modules()) {
            graph.put(module.id(), new LinkedHashSet<>());
        }
        for (ModuleDependency dependency : document.dependencies()) {
            if (graph.containsKey(dependency.sourceModuleId()) && graph.containsKey(dependency.targetModuleId())) {
                graph.get(dependency.sourceModuleId()).add(dependency.targetModuleId());
            }
        }
        ArrayList<String> warnings = new ArrayList<>();
        Set<String> visited = new HashSet<>();
        Set<String> stack = new HashSet<>();
        ArrayDeque<String> path = new ArrayDeque<>();
        for (String moduleId : graph.keySet()) {
            detectCycles(moduleId, graph, visited, stack, path, warnings);
        }
        return warnings;
    }

    private void detectCycles(
            String moduleId,
            Map<String, Set<String>> graph,
            Set<String> visited,
            Set<String> stack,
            ArrayDeque<String> path,
            List<String> warnings
    ) {
        if (stack.contains(moduleId)) {
            warnings.add("Dependencia cíclica detectada en mapa de módulos cerca de '" + moduleId + "'.");
            return;
        }
        if (!visited.add(moduleId)) {
            return;
        }
        stack.add(moduleId);
        path.addLast(moduleId);
        for (String target : graph.getOrDefault(moduleId, Set.of())) {
            detectCycles(target, graph, visited, stack, path, warnings);
        }
        path.removeLast();
        stack.remove(moduleId);
    }

    private List<String> warnAboutDenseSharedModules(ModuleMapDocument document) {
        ArrayList<String> warnings = new ArrayList<>();
        Map<String, Integer> incoming = new HashMap<>();
        for (ModuleDependency dependency : document.dependencies()) {
            incoming.merge(dependency.targetModuleId(), 1, Integer::sum);
        }
        for (ModuleNode module : document.modules()) {
            int count = incoming.getOrDefault(module.id(), 0);
            if (count >= 4 && isSharedLike(module) && module.description().isBlank() && module.responsibility().isBlank()) {
                warnings.add("El módulo transversal '" + module.displayName() + "' recibe " + count
                        + " dependencias y necesita responsabilidad explícita para no parecer cajón de sastre.");
            }
        }
        return warnings;
    }

    private List<String> warnAboutUnderdescribedDependencies(ModuleMapDocument document) {
        ArrayList<String> warnings = new ArrayList<>();
        for (ModuleDependency dependency : document.dependencies()) {
            if (dependency.kind() == DependencyKind.USES && dependency.description().isBlank()) {
                warnings.add("La dependencia '" + dependency.id() + "' solo dice 'Usa'; agrega motivo o dato consumido.");
            }
        }
        return warnings;
    }

    private static boolean containsDirectionLegend(String notes) {
        String normalized = normalize(notes);
        return normalized.contains("depende de") || normalized.contains("usa b") || normalized.contains("a usa b");
    }

    private static boolean isSharedLike(ModuleNode module) {
        String name = normalize(module.displayName() + " " + module.id());
        return module.kind() == ModuleKind.SUPPORT
                || name.contains("compart")
                || name.contains("shared")
                || name.contains("seguridad")
                || name.contains("identidad")
                || name.contains("common");
    }

    private static Map<String, ModuleNode> moduleIndex(ModuleMapDocument document) {
        Map<String, ModuleNode> modules = new LinkedHashMap<>();
        for (ModuleNode module : document.modules()) {
            modules.put(module.id(), module);
        }
        return modules;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
    }
}
