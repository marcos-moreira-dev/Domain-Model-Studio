package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Capacidades declaradas por el worker; no equivalen a soporte de frameworks. */
public record PythonEngineCapability(
        PythonEngineIdentity identity,
        boolean available,
        boolean structuralAnalysisAvailable,
        String minimumLanguageVersion,
        String maximumLanguageVersion,
        Set<String> features,
        boolean projectExecutionAllowed,
        boolean projectImportsAllowed,
        List<String> findings
) {
    public PythonEngineCapability {
        if (identity == null) {
            throw new IllegalArgumentException("La identidad del motor Python es obligatoria.");
        }
        minimumLanguageVersion = normalize(minimumLanguageVersion);
        maximumLanguageVersion = normalize(maximumLanguageVersion);
        features = Set.copyOf(new LinkedHashSet<>(features == null ? Set.of() : features.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList()));
        findings = List.copyOf(findings == null ? List.of() : findings.stream()
                .filter(value -> value != null && !value.isBlank())
                .map(String::strip)
                .toList());
    }

    public boolean isolatedFromProjectExecution() {
        return !projectExecutionAllowed && !projectImportsAllowed;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
