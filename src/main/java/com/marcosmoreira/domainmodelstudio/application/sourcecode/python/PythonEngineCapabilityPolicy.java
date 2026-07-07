package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.ArrayList;
import java.util.List;

/** Evalúa capacidad sin equiparar runtime disponible con extracción estructural disponible. */
public final class PythonEngineCapabilityPolicy {

    public PythonEngineCapabilityAssessment assess(
            PythonEngineCapability capability,
            SourceLanguageVersion requestedVersion
    ) {
        List<String> findings = new ArrayList<>();
        if (capability == null || !capability.available()) {
            findings.add("No se encontró un worker Python ejecutable y compatible.");
            return new PythonEngineCapabilityAssessment(
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", findings);
        }
        if (!capability.identity().protocolCompatible()) {
            findings.add("El worker respondió con un protocolo incompatible.");
            return new PythonEngineCapabilityAssessment(
                    SourceCodeParserCapabilityLevel.UNSUPPORTED,
                    capability.identity().runtimeVersion(), findings);
        }
        if (!capability.isolatedFromProjectExecution()) {
            findings.add("El worker no certifica aislamiento frente a ejecución o imports del proyecto.");
            return new PythonEngineCapabilityAssessment(
                    SourceCodeParserCapabilityLevel.UNSUPPORTED,
                    capability.identity().runtimeVersion(), findings);
        }

        SourceLanguageVersion requested = requestedVersion == null
                ? SourceLanguageVersion.flexible(SourceLanguage.PYTHON)
                : requestedVersion;
        if (requested.language() != SourceLanguage.PYTHON) {
            findings.add("La capacidad consultada no corresponde al lenguaje Python.");
            return new PythonEngineCapabilityAssessment(
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", findings);
        }
        if (!capability.structuralAnalysisAvailable()) {
            findings.add("El protocolo del motor está disponible, pero la extracción estructural aún no está habilitada.");
            return new PythonEngineCapabilityAssessment(
                    SourceCodeParserCapabilityLevel.UNSUPPORTED,
                    capability.identity().runtimeVersion(), findings);
        }
        if (!requested.versionHint().isBlank() && !withinDeclaredRange(capability, requested.versionHint())) {
            findings.add("La versión Python solicitada queda fuera del rango declarado por el worker.");
            return new PythonEngineCapabilityAssessment(
                    SourceCodeParserCapabilityLevel.UNSUPPORTED,
                    capability.identity().runtimeVersion(), findings);
        }

        if (requested.versionHint().isBlank()) {
            findings.add("Sin versión Python explícita; se usará la capacidad declarada por el worker.");
            return new PythonEngineCapabilityAssessment(
                    SourceCodeParserCapabilityLevel.PARTIAL,
                    capability.identity().runtimeVersion(), findings);
        }
        return new PythonEngineCapabilityAssessment(
                SourceCodeParserCapabilityLevel.FULL,
                requested.versionHint(), findings);
    }

    private static boolean withinDeclaredRange(PythonEngineCapability capability, String requestedVersion) {
        var requested = PythonVersion.parse(requestedVersion);
        if (requested.isEmpty()) return false;
        var minimum = PythonVersion.parse(capability.minimumLanguageVersion());
        var maximum = PythonVersion.parse(capability.maximumLanguageVersion());
        return minimum.map(value -> requested.orElseThrow().compareTo(value) >= 0).orElse(true)
                && maximum.map(value -> atOrBelowMaximum(
                        requested.orElseThrow(), value, capability.maximumLanguageVersion())).orElse(true);
    }

    /**
     * Un máximo declarado como 3.13 representa la línea 3.13.x completa; un máximo
     * con patch explícito (por ejemplo 3.13.2) conserva comparación exacta.
     */
    private static boolean atOrBelowMaximum(PythonVersion requested, PythonVersion maximum, String rawMaximum) {
        String normalized = rawMaximum == null ? "" : rawMaximum.strip();
        long numericComponents = java.util.Arrays.stream(normalized.split("\\."))
                .filter(part -> !part.isBlank())
                .count();
        if (numericComponents <= 2) {
            if (requested.major() != maximum.major()) {
                return requested.major() < maximum.major();
            }
            return requested.minor() <= maximum.minor();
        }
        return requested.compareTo(maximum) <= 0;
    }
}
