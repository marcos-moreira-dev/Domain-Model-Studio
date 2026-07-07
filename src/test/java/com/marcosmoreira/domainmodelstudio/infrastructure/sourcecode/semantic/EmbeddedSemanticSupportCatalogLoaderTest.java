package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class EmbeddedSemanticSupportCatalogLoaderTest {
    @Test
    void embeddedCatalogIsVersionedAndMatchesImplementedScopes() {
        var catalog = new EmbeddedSemanticSupportCatalogLoader().load();
        assertEquals(1, catalog.metadata().schemaVersion());
        assertFalse(catalog.metadata().revision().isBlank());
        assertEquals("spring-framework", catalog.resolve("spring-boot").orElseThrow().technologyId());
        assertEquals("angular-core", catalog.resolve("@angular/core").orElseThrow().technologyId());
        assertTrue(catalog.resolve("jpa").orElseThrow().capabilities().stream().anyMatch(c -> c.id().equals("jpa-relations")));
    }

    @Test
    void resolverExposesCatalogRevisionAndCapabilityScope() {
        var catalog = new EmbeddedSemanticSupportCatalogLoader().load();
        var resolution = new ResolveSemanticTechnologySupportUseCase(catalog).resolve("@angular/core", true);
        assertTrue(resolution.matchedByCatalog());
        assertEquals(SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED, resolution.support().supportLevel());
        assertEquals(catalog.metadata().revision(), resolution.support().metadata().get("catalogRevision"));
        assertTrue(resolution.support().supportedSemantics().contains("Decoradores Angular Core"));
    }

    @Test
    void incompatibleSchemaIsRejected() {
        String json = "{\"schemaVersion\":99,\"metadata\":{},\"profiles\":[]}";
        assertThrows(IllegalArgumentException.class, () -> new SemanticSupportCatalogJsonCodec().decode(json));
    }
}
