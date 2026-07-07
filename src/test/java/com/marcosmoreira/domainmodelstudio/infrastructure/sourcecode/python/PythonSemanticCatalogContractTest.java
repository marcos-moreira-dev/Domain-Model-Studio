package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticSupportLevel;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.EmbeddedSemanticSupportCatalogLoader;
import org.junit.jupiter.api.Test;

class PythonSemanticCatalogContractTest {

    @Test
    void catalogPromotesPythonOnlyAfterStructuralAstIsActuallyEnabled() {
        var catalog = new EmbeddedSemanticSupportCatalogLoader().load();
        var profile = catalog.resolve("python").orElseThrow();

        assertEquals(SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED, profile.supportLevel());
        assertFalse(profile.capabilities().isEmpty());
        assertTrue(profile.capabilities().stream().anyMatch(capability -> capability.id().equals("python-typing-structure")));
        assertTrue(profile.capabilities().stream().anyMatch(capability -> capability.id().equals("python-structural-builders")));
        assertEquals("python", catalog.resolve("python-core").orElseThrow().technologyId());
    }
}
