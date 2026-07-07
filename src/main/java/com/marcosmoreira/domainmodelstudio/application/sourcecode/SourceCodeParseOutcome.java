package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceWorkspaceManifest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability.SourceCodeReproducibilityManifest;
import java.util.List;

/** Resultado detallado del pipeline de parsing con modelo neutral y trazabilidad versionada. */
public record SourceCodeParseOutcome(
        ParsedCodeProject project,
        List<SourceCompatibilityProfile> compatibilityProfiles,
        List<SourceCodeParserExecutionTrace> parserExecutions,
        List<String> compatibilityWarnings,
        SourceCodeReproducibilityManifest reproducibilityManifest,
        SourceScanResult scanResult,
        SourceWorkspaceManifest workspaceManifest
) {
    public SourceCodeParseOutcome {
        if (project == null) {
            throw new IllegalArgumentException("El proyecto parseado no puede ser nulo.");
        }
        compatibilityProfiles = List.copyOf(compatibilityProfiles == null ? List.of() : compatibilityProfiles);
        parserExecutions = List.copyOf(parserExecutions == null ? List.of() : parserExecutions);
        compatibilityWarnings = List.copyOf(compatibilityWarnings == null ? List.of() : compatibilityWarnings);
        reproducibilityManifest = reproducibilityManifest == null
                ? SourceCodeReproducibilityManifest.unavailable()
                : reproducibilityManifest;
        scanResult = scanResult == null
                ? new SourceScanResult(List.of(), List.of(), List.of(), List.of())
                : scanResult;
        workspaceManifest = workspaceManifest == null
                ? SourceWorkspaceManifest.unavailable()
                : workspaceManifest;
    }

    public SourceCodeParseOutcome(
            ParsedCodeProject project,
            List<SourceCompatibilityProfile> compatibilityProfiles,
            List<SourceCodeParserExecutionTrace> parserExecutions,
            List<String> compatibilityWarnings,
            SourceCodeReproducibilityManifest reproducibilityManifest,
            SourceScanResult scanResult
    ) {
        this(project, compatibilityProfiles, parserExecutions, compatibilityWarnings,
                reproducibilityManifest, scanResult, null);
    }

    public SourceCodeParseOutcome(
            ParsedCodeProject project,
            List<SourceCompatibilityProfile> compatibilityProfiles,
            List<SourceCodeParserExecutionTrace> parserExecutions,
            List<String> compatibilityWarnings,
            SourceCodeReproducibilityManifest reproducibilityManifest
    ) {
        this(project, compatibilityProfiles, parserExecutions, compatibilityWarnings,
                reproducibilityManifest, null, null);
    }

    public SourceCodeParseOutcome(
            ParsedCodeProject project,
            List<SourceCompatibilityProfile> compatibilityProfiles,
            List<SourceCodeParserExecutionTrace> parserExecutions,
            List<String> compatibilityWarnings
    ) {
        this(project, compatibilityProfiles, parserExecutions, compatibilityWarnings,
                SourceCodeReproducibilityManifest.unavailable(), null, null);
    }

    public boolean hasDegradedExecutions() {
        return parserExecutions.stream().anyMatch(SourceCodeParserExecutionTrace::degraded);
    }
}
