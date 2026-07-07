package com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

class Tanda023CompatibilityCatalogWiringSourceTest {

    @Test
    void bootstrapShouldExposePersistentCatalogThroughImportServices() throws Exception {
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));
        String services = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/services/ImportApplicationServices.java"));

        assertTrue(factory.contains("new FileSystemCompatibilityCatalogRepository("));
        assertTrue(factory.contains("CompatibilityCatalogStoragePaths.defaultDirectory()"));
        assertTrue(factory.contains("new LoadSourceCompatibilityCatalogUseCase("));
        assertTrue(factory.contains("new UpdateSourceCompatibilityCatalogUseCase("));
        assertTrue(services.contains("loadSourceCompatibilityCatalogUseCase()"));
        assertTrue(services.contains("updateSourceCompatibilityCatalogUseCase()"));
    }
}
