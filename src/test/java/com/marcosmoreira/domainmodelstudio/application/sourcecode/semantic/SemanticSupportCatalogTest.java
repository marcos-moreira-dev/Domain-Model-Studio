package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class SemanticSupportCatalogTest {
    @Test
    void aliasesResolveWithoutPretendingCompatibility() {
        var capability = new SemanticSupportCapability("decorators", "Decorators", SemanticCapabilitySupportLevel.SUPPORTED,
                "Core decorators", Set.of(SourceCodeSemanticEvidenceKind.DECORATOR), List.of());
        var profile = new SemanticSupportProfile("angular-core", "Angular Core", SourceLanguage.TYPESCRIPT,
                SourceCodeSemanticSupportLevel.STRUCTURAL_SEMANTICS_SUPPORTED, Set.of("@angular/core"),
                List.of(capability), "", Map.of());
        var catalog = new SemanticSupportCatalog(new SemanticSupportCatalogMetadata("semantic", 1, "r1", LocalDate.now(), ""), List.of(profile));
        assertEquals("angular-core", catalog.resolve("@angular/core").orElseThrow().technologyId());
    }

    @Test
    void validatorRejectsAliasCollisions() {
        var a = new SemanticSupportProfile("a", "A", SourceLanguage.JAVA, SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY,
                Set.of("shared"), List.of(), "", Map.of());
        var b = new SemanticSupportProfile("b", "B", SourceLanguage.JAVA, SourceCodeSemanticSupportLevel.DETECTED_GENERIC_ONLY,
                Set.of("shared"), List.of(), "", Map.of());
        var catalog = new SemanticSupportCatalog(new SemanticSupportCatalogMetadata("semantic", 1, "r1", null, ""), List.of(a,b));
        assertTrue(new SemanticSupportCatalogValidator().validate(catalog).stream().anyMatch(v -> v.contains("Alias")));
    }

    @Test
    void unknownPotentialStructuralImpactIsExplicit() {
        var catalog = new SemanticSupportCatalog(new SemanticSupportCatalogMetadata("semantic", 1, "r1", null, ""), List.of());
        var resolution = new ResolveSemanticTechnologySupportUseCase(catalog).resolve("custom-orm", true);
        assertFalse(resolution.matchedByCatalog());
        assertEquals(SourceCodeSemanticSupportLevel.UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT, resolution.support().supportLevel());
        assertTrue(resolution.support().requiresCaution());
    }
}
