package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Descriptor auditable del comportamiento y límites de un enriquecedor semántico ejecutable. */
public record SemanticPluginDescriptor(
        String pluginId,
        String pluginVersion,
        String technologyId,
        SourceLanguage language,
        SemanticPluginVersionRange technologyVersionRange,
        SourceCodeSemanticSupportLevel supportLevel,
        Set<String> capabilityIds,
        List<SemanticPluginSignal> recognizedSignals,
        Set<SourceCodeSemanticEvidenceKind> generatedEvidenceKinds,
        List<String> knownDegradations,
        Map<String, String> metadata
) {
    public SemanticPluginDescriptor {
        pluginId = required(pluginId, "pluginId");
        pluginVersion = required(pluginVersion, "pluginVersion");
        technologyId = required(technologyId, "technologyId");
        language = language == null ? SourceLanguage.UNKNOWN : language;
        technologyVersionRange = technologyVersionRange == null
                ? SemanticPluginVersionRange.unboundedUnverified("Rango tecnológico no verificado.")
                : technologyVersionRange;
        supportLevel = supportLevel == null ? SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY : supportLevel;
        capabilityIds = normalizedSet(capabilityIds);
        recognizedSignals = List.copyOf(recognizedSignals == null ? List.of() : recognizedSignals);
        generatedEvidenceKinds = Set.copyOf(generatedEvidenceKinds == null
                ? Set.of() : new LinkedHashSet<>(generatedEvidenceKinds));
        knownDegradations = List.copyOf(knownDegradations == null ? List.of()
                : knownDegradations.stream().map(SemanticPluginDescriptor::normalize).filter(v -> !v.isBlank()).toList());
        metadata = Map.copyOf(metadata == null ? Map.of() : metadata);
    }

    public boolean structural() {
        return supportLevel == SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED;
    }

    private static Set<String> normalizedSet(Set<String> values) {
        LinkedHashSet<String> out = new LinkedHashSet<>();
        if (values != null) values.stream().map(SemanticPluginDescriptor::normalize).filter(v -> !v.isBlank()).forEach(out::add);
        return Set.copyOf(out);
    }

    private static String required(String value, String label) {
        String normalized = normalize(value);
        if (normalized.isBlank()) throw new IllegalArgumentException(label + " no puede estar vacío.");
        return normalized;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
