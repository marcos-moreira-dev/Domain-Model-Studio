package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class Tanda029SemanticSupportCatalogSourceTest {
    @Test
    void semanticCatalogIsDistinctFromVersionCompatibilityCatalog() throws Exception {
        String catalog = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/semantic/SemanticSupportCatalog.java"));
        String resource = Files.readString(Path.of("src/main/resources/com/marcosmoreira/domainmodelstudio/sourcecode/semantic/default-semantic-support-catalog-v1.json"));
        assertFalse(catalog.contains("CompatibilityRule"));
        assertTrue(resource.contains("capabilities"));
        assertTrue(resource.contains("supportedSemantics"));
    }

    @Test
    void bootstrapExposesSemanticResolverForNextPreviewUi() throws Exception {
        String factory = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));
        String imports = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/services/ImportApplicationServices.java"));
        assertTrue(factory.contains("EmbeddedSemanticSupportCatalogLoader"));
        assertTrue(factory.contains("ResolveSemanticTechnologySupportUseCase"));
        assertTrue(imports.contains("resolveSemanticTechnologySupportUseCase"));
    }
}
