package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SourceCodeSemanticSupportLevel;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.EmbeddedSemanticSupportCatalogLoader;
import org.junit.jupiter.api.Test;

class PythonDjangoOrmSemanticCatalogTest {

    @Test
    void catalogResolvesDjangoWithoutClaimingAllPythonFrameworkSemantics() {
        var profile = new EmbeddedSemanticSupportCatalogLoader().load().resolve("django").orElseThrow();
        assertEquals("django-orm", profile.technologyId());
        assertEquals(SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED, profile.supportLevel());
        assertTrue(profile.capabilities().stream().anyMatch(capability -> capability.id().equals("django-relational-fields")));
        assertTrue(profile.cautionMessage().contains("campos de terceros"));
    }
}
