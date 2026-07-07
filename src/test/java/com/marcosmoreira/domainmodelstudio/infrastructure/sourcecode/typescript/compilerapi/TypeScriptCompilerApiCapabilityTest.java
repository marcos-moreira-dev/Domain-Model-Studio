package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class TypeScriptCompilerApiCapabilityTest {

    @Test
    void matchingCompilerShouldBeFullAndPreferredOverHeuristicFallback() {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.2");
        SourceRoot root = new SourceRoot("frontend", "Frontend", Path.of("frontend"),
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiRuntime runtime = new TypeScriptCompilerApiRuntime(
                "node", "v22", Path.of("fake-typescript.js"), "5.8.3");
        TypeScriptCompilerApiSourceCodeParserAdapter compiler = new TypeScriptCompilerApiSourceCodeParserAdapter(
                ignored -> Optional.of(runtime));
        SourceCodeParserRegistry registry = new SourceCodeParserRegistry(List.of(
                compiler,
                new TypeScriptSourceCodeParserAdapter()
        ));

        var selection = registry.selectionFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null)).orElseThrow();

        assertEquals("typescript-compiler-api", selection.capability().backend().id());
        assertEquals(SourceCodeParserCapabilityLevel.FULL, selection.capability().level());
        assertTrue(selection.capability().syntaxVersionEnforced());
    }

    @Test
    void unavailableCompilerShouldSelectHeuristicFallbackWithoutPretendingFullSupport() {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.2");
        SourceRoot root = new SourceRoot("frontend", "Frontend", Path.of("frontend"),
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiSourceCodeParserAdapter compiler = new TypeScriptCompilerApiSourceCodeParserAdapter(
                ignored -> Optional.empty());
        SourceCodeParserRegistry registry = new SourceCodeParserRegistry(List.of(
                compiler,
                new TypeScriptSourceCodeParserAdapter()
        ));

        var selection = registry.selectionFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null)).orElseThrow();

        assertEquals("typescript-lexical-semantic", selection.capability().backend().id());
        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, selection.capability().level());
    }

    @Test
    void mismatchedCompilerMinorShouldNotBeatReviewedHeuristicFallback() {
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.7.2");
        SourceRoot root = new SourceRoot("frontend", "Frontend", Path.of("frontend"),
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiRuntime runtime = new TypeScriptCompilerApiRuntime(
                "node", "v22", Path.of("fake-typescript.js"), "5.8.3");
        SourceCodeParserRegistry registry = new SourceCodeParserRegistry(List.of(
                new TypeScriptCompilerApiSourceCodeParserAdapter(ignored -> Optional.of(runtime)),
                new TypeScriptSourceCodeParserAdapter()
        ));

        var selection = registry.selectionFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null)).orElseThrow();

        assertEquals("typescript-lexical-semantic", selection.capability().backend().id());
        assertEquals(SourceCodeParserCapabilityLevel.PARTIAL, selection.capability().level());
    }
}
