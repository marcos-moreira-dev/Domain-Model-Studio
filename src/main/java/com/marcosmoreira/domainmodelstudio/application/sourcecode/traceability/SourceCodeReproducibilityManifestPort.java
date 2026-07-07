package com.marcosmoreira.domainmodelstudio.application.sourcecode.traceability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserExecutionTrace;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import java.util.List;

/** Frontera para producir identidad reproducible sin acoplar aplicación a Files/MessageDigest. */
@FunctionalInterface
public interface SourceCodeReproducibilityManifestPort {
    SourceCodeReproducibilityManifest create(
            SourceScanResult scan,
            List<SourceCompatibilityProfile> compatibilityProfiles,
            List<SourceCodeParserExecutionTrace> parserExecutions,
            ParsedCodeProject normalizedProject
    );

    static SourceCodeReproducibilityManifestPort disabled() {
        return (scan, profiles, executions, project) -> SourceCodeReproducibilityManifest.unavailable();
    }
}
