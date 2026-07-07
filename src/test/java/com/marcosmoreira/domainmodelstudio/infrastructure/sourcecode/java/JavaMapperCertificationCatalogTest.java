package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import org.junit.jupiter.api.Test;

class JavaMapperCertificationCatalogTest {
    private final JavaMapperCertificationCatalog catalog = new JavaMapperCertificationCatalog();

    @Test
    void shouldCertifyJava21FinalGrammarWithoutMagicCutoff() {
        var assessment = catalog.assess(21, false);

        assertEquals(SourceCodeParserCapabilityLevel.FULL, assessment.level());
        assertTrue(assessment.findings().stream().anyMatch(value -> value.contains("certificado")));
    }

    @Test
    void shouldDowngradeJava21WhenPreviewEnablesUnmappedCompactSources() {
        var assessment = catalog.assess(21, true);

        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, assessment.level());
        assertTrue(assessment.findings().stream().anyMatch(value -> value.contains("compact source files")));
        assertTrue(assessment.findings().stream().anyMatch(value -> value.contains("Preview habilitado")));
    }

    @Test
    void shouldKeepJava23FullWhenPreviewIsDisabled() {
        var assessment = catalog.assess(23, false);

        assertEquals(SourceCodeParserCapabilityLevel.FULL, assessment.level());
    }

    @Test
    void shouldExplainWhyJava25IsPartialInsteadOfUsingAReleaseThreshold() {
        var assessment = catalog.assess(25, false);

        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, assessment.level());
        assertTrue(assessment.findings().stream().anyMatch(value -> value.contains("module import declarations")));
        assertTrue(assessment.findings().stream().anyMatch(value -> value.contains("compact source files")));
    }

    @Test
    void shouldReturnUnknownForReleaseBeyondKnownCatalog() {
        var assessment = catalog.assess(27, false);

        assertEquals(SourceCodeParserCapabilityLevel.UNKNOWN, assessment.level());
        assertTrue(assessment.findings().stream().anyMatch(value -> value.contains("posterior al catálogo")));
    }
}
