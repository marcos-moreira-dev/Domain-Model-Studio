package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import java.util.List;

/** Resultado versionado de certificar el mapper Java frente a una release y política preview. */
record JavaMapperCertificationAssessment(
        SourceCodeParserCapabilityLevel level,
        int release,
        boolean previewEnabled,
        List<String> findings
) {
    JavaMapperCertificationAssessment {
        level = level == null ? SourceCodeParserCapabilityLevel.UNKNOWN : level;
        findings = List.copyOf(findings == null ? List.of() : findings);
    }
}
