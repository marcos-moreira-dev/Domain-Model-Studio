package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.List;

/** Resultado de evaluar una versión solicitada contra capacidades declaradas. */
public record PythonEngineCapabilityAssessment(
        SourceCodeParserCapabilityLevel level,
        String effectiveVersion,
        List<String> findings
) {
    public PythonEngineCapabilityAssessment {
        level = level == null ? SourceCodeParserCapabilityLevel.UNKNOWN : level;
        effectiveVersion = effectiveVersion == null ? "" : effectiveVersion.strip();
        findings = List.copyOf(findings == null ? List.of() : findings);
    }
}
