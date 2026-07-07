package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/**
 * Une el registro auditable con implementaciones ejecutables reales.
 * Falla rápido ante plugins sin descriptor, duplicados de fase o bindings huérfanos.
 */
public final class SemanticPluginRuntime {
    private final SemanticPluginRegistry registry;
    private final List<ExecutableSemanticPlugin> executables;

    public SemanticPluginRuntime(SemanticPluginRegistry registry, List<? extends ExecutableSemanticPlugin> executables) {
        if (registry == null) throw new IllegalArgumentException("registry no puede ser nulo.");
        this.registry = registry;
        this.executables = List.copyOf(executables == null ? List.of() : executables);
        validateBindings();
    }

    public SemanticPluginRegistry registry() {
        return registry;
    }

    public List<ExecutableSemanticPlugin> executables() {
        return executables;
    }

    public Optional<SemanticPluginDescriptor> descriptor(String pluginId) {
        return registry.byPluginId(pluginId);
    }

    public <T extends ExecutableSemanticPlugin> List<T> plugins(Class<T> contract, SourceLanguage language) {
        if (contract == null) return List.of();
        SourceLanguage expectedLanguage = language == null ? SourceLanguage.UNKNOWN : language;
        return executables.stream()
                .filter(contract::isInstance)
                .map(contract::cast)
                .filter(plugin -> expectedLanguage == SourceLanguage.UNKNOWN || plugin.language() == expectedLanguage)
                .sorted(Comparator.comparingInt(ExecutableSemanticPlugin::order)
                        .thenComparing(ExecutableSemanticPlugin::pluginId))
                .toList();
    }

    public List<ExecutableSemanticPlugin> plugins(SemanticPluginExecutionPhase phase, SourceLanguage language) {
        SemanticPluginExecutionPhase expectedPhase = phase == null
                ? SemanticPluginExecutionPhase.PROJECT_POST_PROCESSING : phase;
        SourceLanguage expectedLanguage = language == null ? SourceLanguage.UNKNOWN : language;
        return executables.stream()
                .filter(plugin -> plugin.phase() == expectedPhase)
                .filter(plugin -> expectedLanguage == SourceLanguage.UNKNOWN || plugin.language() == expectedLanguage)
                .sorted(Comparator.comparingInt(ExecutableSemanticPlugin::order)
                        .thenComparing(ExecutableSemanticPlugin::pluginId))
                .toList();
    }

    private void validateBindings() {
        List<String> problems = new ArrayList<>();
        Set<String> bindingKeys = new LinkedHashSet<>();
        for (ExecutableSemanticPlugin plugin : executables) {
            if (plugin == null) {
                problems.add("Binding semántico nulo.");
                continue;
            }
            if (registry.byPluginId(plugin.pluginId()).isEmpty()) {
                problems.add("Plugin ejecutable sin descriptor: " + plugin.pluginId());
            }
            String key = plugin.pluginId() + "|" + plugin.phase();
            if (!bindingKeys.add(key)) {
                problems.add("Binding duplicado para plugin/fase: " + key);
            }
        }
        if (!problems.isEmpty()) {
            throw new IllegalStateException("Runtime semántico inválido: " + String.join("; ", problems));
        }
    }
}
