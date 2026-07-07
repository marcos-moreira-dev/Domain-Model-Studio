package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;

class Tanda043ExecutableSemanticRuntimeSourceTest {

    @Test
    void parsersShouldConsumeRuntimePipelinesInsteadOfConstructingFrameworkEnrichersDirectly() throws Exception {
        String javaBase = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaAstModelExtractorBase.java");
        String javaExtractor = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/java/JavaAstModelExtractor.java");
        String python = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/python/PythonEngineContractSourceCodeParserAdapter.java");
        String tsLexical = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/TypeScriptModelExtractor.java");
        String tsCompiler = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/typescript/compilerapi/TypeScriptCompilerApiJsonMapper.java");

        assertFalse(javaBase.contains("new JavaSpringSemanticEnricher"));
        assertFalse(javaBase.contains("new JavaJpaSemanticEnricher"));
        assertFalse(javaBase.contains("new JavaLombokSemanticEnricher"));
        assertFalse(javaExtractor.contains("springEnricher"));
        assertFalse(javaExtractor.contains("jpaEnricher"));
        assertFalse(javaExtractor.contains("lombokEnricher"));
        assertFalse(python.contains("new PythonDjangoOrmSemanticEnricher"));
        assertFalse(tsLexical.contains("TypeScriptAngularSemanticEnricher.enrich"));
        assertFalse(tsCompiler.contains("TypeScriptAngularSemanticEnricher.enrich"));

        assertTrue(javaBase.contains("JavaAstSemanticPluginPipeline"));
        assertTrue(python.contains("ParsedCodeProjectSemanticPluginPipeline"));
        assertTrue(tsLexical.contains("TypeScriptSemanticPluginPipeline"));
        assertTrue(tsCompiler.contains("TypeScriptSemanticPluginPipeline"));
    }

    @Test
    void runtimeFactoryShouldBeSingleBindingPointForAllFiveInitialPlugins() throws Exception {
        String factory = read("src/main/java/com/marcosmoreira/domainmodelstudio/infrastructure/sourcecode/semantic/DefaultExecutableSemanticPluginRuntimeFactory.java");
        assertTrue(factory.contains("JavaSemanticPluginBindings.create()"));
        assertTrue(factory.contains("TypeScriptSemanticPluginBindings.create()"));
        assertTrue(factory.contains("PythonSemanticPluginBindings.create()"));
    }

    private static String read(String path) throws Exception {
        return Files.readString(Path.of(path));
    }
}
