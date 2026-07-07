package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class JavaSemanticEnricherArchitectureTest {

    @Test
    void javaAstExtractorShouldDelegateFrameworkSemanticsThroughExecutablePluginBindings() throws Exception {
        Path base = Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java");
        String extractor = Files.readString(base.resolve("JavaAstModelExtractor.java"), StandardCharsets.UTF_8);
        String bindings = Files.readString(base.resolve("JavaSemanticPluginBindings.java"), StandardCharsets.UTF_8);

        assertTrue(extractor.contains("JavaAstSemanticPluginPipeline"));
        assertTrue(bindings.contains("JavaSpringSemanticEnricher"));
        assertTrue(bindings.contains("JavaJpaSemanticEnricher"));
        assertTrue(bindings.contains("JavaLombokSemanticEnricher"));
        assertTrue(bindings.contains("SemanticPluginIds.SPRING_CORE_WEB"));
        assertTrue(bindings.contains("SemanticPluginIds.JPA_RELATIONS"));
        assertTrue(bindings.contains("SemanticPluginIds.LOMBOK_GENERATED_MEMBERS"));

        assertFalse(extractor.contains("new JavaSpringSemanticEnricher"));
        assertFalse(extractor.contains("new JavaJpaSemanticEnricher"));
        assertFalse(extractor.contains("new JavaLombokSemanticEnricher"));
    }

    @Test
    void enrichersShouldRemainReviewableAndDeclare025SemanticContract() throws Exception {
        Path base = Path.of("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java");
        for (String file : new String[]{
                "JavaSpringSemanticEnricher.java",
                "JavaJpaSemanticEnricher.java",
                "JavaLombokSemanticEnricher.java"}) {
            String source = Files.readString(base.resolve(file), StandardCharsets.UTF_8);
            assertTrue(source.lines().count() < 450, () -> file + " debe permanecer bajo 450 líneas");
            assertTrue(source.contains("STRUCTURAL_SEMANTICS_SUPPORTED"),
                    () -> file + " debe declarar el alcance semántico del contrato 025");
        }
    }
}
