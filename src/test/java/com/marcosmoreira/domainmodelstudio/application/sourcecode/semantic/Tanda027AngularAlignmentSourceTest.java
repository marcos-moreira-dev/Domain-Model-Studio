package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda027AngularAlignmentSourceTest {

    @Test
    void angularEnrichmentShouldRequireImportProvenanceAndBeSharedByBothBackends() throws Exception {
        String enricher = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptAngularSemanticEnricher.java"));
        String lexical = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptModelExtractor.java"));
        String bindings = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptSemanticPluginBindings.java"));
        String compilerMapper = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/compilerapi/TypeScriptCompilerApiJsonMapper.java"));

        assertTrue(enricher.contains("@angular/core"));
        assertTrue(enricher.contains("resolveDecorator"));
        assertTrue(lexical.contains("TypeScriptSemanticPluginPipeline"));
        assertTrue(compilerMapper.contains("TypeScriptSemanticPluginPipeline"));
        assertTrue(bindings.contains("TypeScriptAngularSemanticEnricher.enrich"));
        assertTrue(bindings.contains("SemanticPluginIds.ANGULAR_CORE"));
        assertFalse(compilerMapper.contains("angularKind("));
    }

    @Test
    void injectableShouldNotBeHardcodedAsBusinessService() throws Exception {
        String enricher = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptAngularSemanticEnricher.java"));
        assertTrue(enricher.contains("case \"Injectable\" -> \"injectable\""));
        assertFalse(enricher.contains("case \"Injectable\" -> \"service\""));
    }
}
