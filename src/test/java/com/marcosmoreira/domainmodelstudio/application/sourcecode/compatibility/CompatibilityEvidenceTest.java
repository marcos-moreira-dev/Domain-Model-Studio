package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeConfidence;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class CompatibilityEvidenceTest {

    @Test
    void evidenceKeepsDetectionTraceWithoutDependingOnUi() {
        CompatibilityEvidence evidence = CompatibilityEvidence.file(
                CompatibilityEvidenceKind.BUILD_DESCRIPTOR,
                "backend/pom.xml",
                "maven.compiler.release",
                "21",
                ParsedCodeConfidence.HIGH
        );

        assertEquals("backend/pom.xml", evidence.location());
        assertEquals("21", evidence.observedValue());
        assertFalse(evidence.sourceSpan().isKnown());
    }
}
