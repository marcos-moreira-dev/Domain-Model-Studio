package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda036SemanticPluginRegistrySourceTest {

    @Test
    void enrichersShouldPublishStablePluginIdentityInsteadOfAnonymousFrameworkTags() throws Exception {
        assertContains("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaSpringSemanticEnricher.java",
                "SemanticPluginIds.SPRING_CORE_WEB");
        assertContains("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaJpaSemanticEnricher.java",
                "SemanticPluginIds.JPA_RELATIONS");
        assertContains("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaLombokSemanticEnricher.java",
                "SemanticPluginIds.LOMBOK_GENERATED_MEMBERS");
        assertContains("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptAngularSemanticEnricher.java",
                "SemanticPluginIds.ANGULAR_CORE");
        assertContains("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonDjangoOrmSemanticEnricher.java",
                "SemanticPluginIds.DJANGO_ORM");
    }

    @Test
    void bootstrapShouldValidateRegistryAgainstCatalogAndExposeResolverThroughApplicationServices() throws Exception {
        String factory = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/bootstrap/ApplicationServicesFactory.java"));
        String facade = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/services/ImportApplicationServices.java"));

        assertTrue(factory.contains("DefaultSemanticPluginRegistryFactory"));
        assertTrue(factory.contains("SemanticPluginRegistryValidator"));
        assertTrue(factory.contains("SemanticPluginCatalogAlignmentValidator"));
        assertTrue(factory.contains("ResolveSemanticPluginUseCase"));
        assertTrue(facade.contains("resolveSemanticPluginUseCase"));
        assertFalse(factory.contains("statusBar"));
    }

    @Test
    void registryShouldRemainSeparateFromCompatibilityAndDeclarativeSupportCatalogs() throws Exception {
        String registry = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/semantic/SemanticPluginRegistry.java"));
        String factory = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/semantic/DefaultSemanticPluginRegistryFactory.java"));

        assertFalse(registry.contains("CompatibilityCatalog"));
        assertTrue(factory.contains("REGISTRY_REVISION"));
        assertTrue(factory.contains("UNBOUNDED_UNVERIFIED") || factory.contains("unboundedUnverified"));
        assertFalse(factory.contains("spring-framework-version-supported"));
    }

    private void assertContains(String path, String token) throws Exception {
        assertTrue(Files.readString(Path.of(path)).contains(token), path + " debe contener " + token);
    }
}
