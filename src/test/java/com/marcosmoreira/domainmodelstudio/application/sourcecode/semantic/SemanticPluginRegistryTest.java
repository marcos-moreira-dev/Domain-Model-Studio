package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.DefaultSemanticPluginRegistryFactory;
import org.junit.jupiter.api.Test;

class SemanticPluginRegistryTest {

    @Test
    void resolverShouldExposeRegistryRevisionAndOnlyTechnologySpecificPlugins() {
        ResolveSemanticPluginUseCase resolver = new ResolveSemanticPluginUseCase(
                new DefaultSemanticPluginRegistryFactory().create());

        SemanticPluginResolution angular = resolver.resolve("angular-core");
        SemanticPluginResolution unknown = resolver.resolve("unknown-lib");

        assertTrue(angular.hasExecutablePlugin());
        assertEquals(1, angular.plugins().size());
        assertEquals(SemanticPluginIds.ANGULAR_CORE, angular.plugins().getFirst().pluginId());
        assertFalse(angular.registryRevision().isBlank());
        assertFalse(unknown.hasExecutablePlugin());
    }
}
