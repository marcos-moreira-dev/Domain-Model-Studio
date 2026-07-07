package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityOverride;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Solicitud para importar un directorio de código fuente hacia UML Clases. */
public record SourceCodeImportRequest(
        Path projectRoot,
        List<SourceLanguageVersion> preferredLanguageVersions,
        boolean includeTests,
        List<SourceCompatibilityOverride> compatibilityOverrides
) {
    public SourceCodeImportRequest {
        if (projectRoot == null) {
            throw new IllegalArgumentException("La carpeta raíz del proyecto fuente no puede ser nula.");
        }
        preferredLanguageVersions = List.copyOf(preferredLanguageVersions == null
                ? List.of()
                : preferredLanguageVersions);
        compatibilityOverrides = uniqueOverrides(compatibilityOverrides);
    }

    /** Compatibilidad binaria/fuente con las tandas previas: sin overrides por source root. */
    public SourceCodeImportRequest(
            Path projectRoot,
            List<SourceLanguageVersion> preferredLanguageVersions,
            boolean includeTests
    ) {
        this(projectRoot, preferredLanguageVersions, includeTests, List.of());
    }

    public static SourceCodeImportRequest flexible(Path projectRoot) {
        return new SourceCodeImportRequest(projectRoot, List.of(), false, List.of());
    }

    public SourceCodeImportRequest withCompatibilityOverrides(List<SourceCompatibilityOverride> overrides) {
        return new SourceCodeImportRequest(projectRoot, preferredLanguageVersions, includeTests, overrides);
    }

    public SourceCodeImportRequest withIncludeTests(boolean value) {
        return new SourceCodeImportRequest(projectRoot, preferredLanguageVersions, value, compatibilityOverrides);
    }

    private static List<SourceCompatibilityOverride> uniqueOverrides(List<SourceCompatibilityOverride> values) {
        Map<String, SourceCompatibilityOverride> byKey = new LinkedHashMap<>();
        for (SourceCompatibilityOverride override : values == null
                ? List.<SourceCompatibilityOverride>of()
                : values) {
            if (override != null) {
                byKey.put(override.key(), override);
            }
        }
        return List.copyOf(byKey.values());
    }
}
