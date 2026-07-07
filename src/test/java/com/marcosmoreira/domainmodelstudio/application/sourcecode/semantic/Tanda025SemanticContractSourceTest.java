package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import org.junit.jupiter.api.Test;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class Tanda025SemanticContractSourceTest {

    @Test
    void semanticContractVocabularyMustExist() throws Exception {
        Path sourceRoot = Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/semantic");

        assertTrue(Files.exists(sourceRoot.resolve("SourceCodeSemanticAssertion.java")));
        assertTrue(Files.exists(sourceRoot.resolve("SourceCodeSemanticContractPolicy.java")));
        assertTrue(Files.exists(sourceRoot.resolve("SourceCodeSemanticTechnologySupport.java")));
    }

    @Test
    void parsedCodeMetadataMustExposeSemanticKeys() throws Exception {
        String source = Files.readString(Path.of(
                "src/main/java/com/marcosmoreira/domainmodelstudio/application/sourcecode/ParsedCodeMetadataKeys.java"));

        assertTrue(source.contains("SEMANTIC_ASSERTION_STATUS"));
        assertTrue(source.contains("SEMANTIC_EVIDENCE_KIND"));
        assertTrue(source.contains("SEMANTIC_SUPPORT_LEVEL"));
    }
}
