package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginCatalogAlignmentValidator;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginIds;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginRegistryValidator;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic.SemanticPluginVersionRangeMode;
import org.junit.jupiter.api.Test;

class DefaultSemanticPluginRegistryFactoryTest {

    @Test
    void registryShouldExposeFiveAuditableExecutablePlugins() {
        SemanticPluginRegistry registry = new DefaultSemanticPluginRegistryFactory().create();

        assertEquals(1, registry.metadata().schemaVersion());
        assertEquals(6, registry.plugins().size());
        assertTrue(registry.byPluginId(SemanticPluginIds.SPRING_CORE_WEB).isPresent());
        assertTrue(registry.byPluginId(SemanticPluginIds.JPA_RELATIONS).isPresent());
        assertTrue(registry.byPluginId(SemanticPluginIds.LOMBOK_GENERATED_MEMBERS).isPresent());
        assertTrue(registry.byPluginId(SemanticPluginIds.ANGULAR_CORE).isPresent());
        assertTrue(registry.byPluginId(SemanticPluginIds.DJANGO_ORM).isPresent());
        assertTrue(registry.byPluginId(SemanticPluginIds.FASTAPI_HTTP).isPresent());
    }

    @Test
    void registryShouldValidateAndAlignWithDeclaredSemanticCatalog() {
        SemanticPluginRegistry registry = new DefaultSemanticPluginRegistryFactory().create();
        var catalog = new EmbeddedSemanticSupportCatalogLoader().load();

        assertTrue(new SemanticPluginRegistryValidator().validate(registry).isEmpty());
        assertTrue(new SemanticPluginCatalogAlignmentValidator().validate(registry, catalog).isEmpty());
    }

    @Test
    void pluginsShouldDeclareSignalsEvidenceDegradationsAndHonestVersionPolicy() {
        SemanticPluginRegistry registry = new DefaultSemanticPluginRegistryFactory().create();

        assertTrue(registry.plugins().stream().allMatch(plugin -> !plugin.recognizedSignals().isEmpty()));
        assertTrue(registry.plugins().stream().allMatch(plugin -> !plugin.generatedEvidenceKinds().isEmpty()));
        assertTrue(registry.plugins().stream().allMatch(plugin -> !plugin.knownDegradations().isEmpty()));
        assertTrue(registry.plugins().stream().allMatch(plugin ->
                plugin.technologyVersionRange().mode() == SemanticPluginVersionRangeMode.UNBOUNDED_UNVERIFIED));
        assertTrue(registry.byPluginId(SemanticPluginIds.ANGULAR_CORE).orElseThrow().recognizedSignals().stream()
                .anyMatch(signal -> signal.provenanceRequired()));
        assertTrue(registry.byPluginId(SemanticPluginIds.DJANGO_ORM).orElseThrow().recognizedSignals().stream()
                .anyMatch(signal -> signal.provenanceRequired()));
    }
}
