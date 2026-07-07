package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class JavaSyntaxFeatureCatalogTest {
    @Test
    void shouldExposeFinalJava21FamiliesWithoutEnablingPreview() {
        var features = features(21, false);

        assertTrue(features.contains(JavaSyntaxFeature.RECORDS));
        assertTrue(features.contains(JavaSyntaxFeature.SEALED_TYPES));
        assertTrue(features.contains(JavaSyntaxFeature.RECORD_PATTERNS));
        assertTrue(features.contains(JavaSyntaxFeature.PATTERN_MATCHING_SWITCH));
        assertFalse(features.contains(JavaSyntaxFeature.COMPACT_SOURCE_FILES));
        assertFalse(features.contains(JavaSyntaxFeature.STRING_TEMPLATES));
    }

    @Test
    void shouldGatePreviewFamiliesByExactRelease() {
        var java21Preview = features(21, true);
        var java23Preview = features(23, true);

        assertTrue(java21Preview.contains(JavaSyntaxFeature.COMPACT_SOURCE_FILES));
        assertTrue(java21Preview.contains(JavaSyntaxFeature.STRING_TEMPLATES));
        assertTrue(java23Preview.contains(JavaSyntaxFeature.MODULE_IMPORT_DECLARATIONS));
        assertTrue(java23Preview.contains(JavaSyntaxFeature.PRIMITIVE_TYPES_IN_PATTERNS));
        assertFalse(java23Preview.contains(JavaSyntaxFeature.STRING_TEMPLATES),
                "Un preview retirado no debe quedar habilitado para releases posteriores.");
    }

    @Test
    void shouldPromoteModuleImportsAndCompactSourcesToFinalInJava25() {
        var features = features(25, false);

        assertTrue(features.contains(JavaSyntaxFeature.MODULE_IMPORT_DECLARATIONS));
        assertTrue(features.contains(JavaSyntaxFeature.COMPACT_SOURCE_FILES));
        assertTrue(features.contains(JavaSyntaxFeature.FLEXIBLE_CONSTRUCTOR_BODIES));
        assertEquals(JavaSyntaxFeatureStage.FINAL,
                JavaSyntaxFeatureCatalog.gate(JavaSyntaxFeature.MODULE_IMPORT_DECLARATIONS).stageIn(25, false));
    }

    private static Set<JavaSyntaxFeature> features(int release, boolean preview) {
        return JavaSyntaxFeatureCatalog.featuresAvailableIn(release, preview).stream()
                .map(JavaSyntaxFeatureGate::feature)
                .collect(Collectors.toSet());
    }
}
