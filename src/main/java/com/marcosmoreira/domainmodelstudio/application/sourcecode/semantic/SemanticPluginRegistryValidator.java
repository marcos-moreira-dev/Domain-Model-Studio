package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Rechaza registros ambiguos o plugins que declaran semántica estructural sin trazabilidad. */
public final class SemanticPluginRegistryValidator {
    public List<String> validate(SemanticPluginRegistry registry) {
        LinkedHashSet<String> problems = new LinkedHashSet<>();
        if (registry == null) return List.of("El registro semántico no puede ser nulo.");
        if (registry.metadata().schemaVersion() != 1) problems.add("schemaVersion de plugins no soportado: " + registry.metadata().schemaVersion());
        if (registry.plugins().isEmpty()) problems.add("El registro semántico no contiene plugins.");
        Set<String> pluginIds = new HashSet<>();
        for (SemanticPluginDescriptor plugin : registry.plugins()) {
            if (!pluginIds.add(plugin.pluginId().toLowerCase())) problems.add("pluginId duplicado: " + plugin.pluginId());
            if (plugin.structural() && plugin.capabilityIds().isEmpty()) problems.add("Plugin estructural sin capacidades: " + plugin.pluginId());
            if (plugin.structural() && plugin.recognizedSignals().isEmpty()) problems.add("Plugin estructural sin señales reconocidas: " + plugin.pluginId());
            if (plugin.structural() && plugin.generatedEvidenceKinds().isEmpty()) problems.add("Plugin estructural sin evidencia generada: " + plugin.pluginId());
            Set<String> signalIds = new HashSet<>();
            for (SemanticPluginSignal signal : plugin.recognizedSignals()) {
                if (!signalIds.add(signal.id().toLowerCase())) problems.add("Señal duplicada en " + plugin.pluginId() + ": " + signal.id());
            }
        }
        return List.copyOf(problems);
    }
}
