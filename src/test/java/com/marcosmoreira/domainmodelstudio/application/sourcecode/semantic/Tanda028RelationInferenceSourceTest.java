package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class Tanda028RelationInferenceSourceTest {

    @Test
    void internalNameBasedRelationsStayReviewOnlyAndMapperFiltersThem() throws Exception {
        String internal = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/ParsedCodeInternalRelationInferencePolicy.java"));
        String mapper = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/umlclass/SourceCodeToUmlClassDiagramMapper.java"));

        assertTrue(internal.contains("SourceCodeRelationInferencePolicy.namingConvention"));
        assertTrue(mapper.contains("SourceCodeRelationInferencePolicy.visibleByDefault"));
        assertFalse(mapper.contains("NAMING_CONVENTION -> UmlRelationKind"));
    }

    @Test
    void javaAndTypescriptPipelinesUseTransversalRelationPolicy() throws Exception {
        String javaExtractor = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaAstModelExtractorBase.java"));
        String javaSupport = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaRelationSemanticSupport.java"));
        String tsExtractor = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptModelExtractorSemantics.java"));
        String tsSupport = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptRelationSemanticSupport.java"));
        String compilerMapper = Files.readString(Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/compilerapi/TypeScriptCompilerApiJsonMapper.java"));

        assertTrue(javaExtractor.contains("JavaRelationSemanticSupport"));
        assertTrue(javaSupport.contains("SourceCodeRelationInferencePolicy"));
        assertTrue(tsExtractor.contains("TypeScriptRelationSemanticSupport"));
        assertTrue(compilerMapper.contains("TypeScriptRelationSemanticSupport"));
        assertTrue(tsSupport.contains("SourceCodeRelationInferencePolicy"));
    }
}
