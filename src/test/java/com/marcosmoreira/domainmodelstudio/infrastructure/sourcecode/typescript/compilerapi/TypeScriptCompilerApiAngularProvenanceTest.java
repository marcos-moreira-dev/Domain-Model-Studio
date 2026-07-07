package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class TypeScriptCompilerApiAngularProvenanceTest {

    @Test
    void compilerApiMapperShouldShareTheSameImportProvenanceRule() {
        SourceRoot root = new SourceRoot("frontend", "Frontend", Path.of("frontend"), SourceRootKind.FRONTEND,
                List.of(SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.9")));
        SourceCodeParseRequest request = new SourceCodeParseRequest(root,
                SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.9"), List.of());

        Map<String, Object> fakeType = type("FakeView", "Component", "custom-ui", "Component");
        Map<String, Object> angularType = type("RealView", "NgComponent", "@angular/core", "NgComponent");
        Map<String, Object> rootJson = Map.of(
                "compilerVersion", "5.9.0",
                "types", List.of(fakeType, angularType),
                "relations", List.of(),
                "warnings", List.of()
        );

        var project = new TypeScriptCompilerApiJsonMapper().map(request, rootJson);
        var fake = project.types().stream().filter(type -> type.simpleName().equals("FakeView")).findFirst().orElseThrow();
        var real = project.types().stream().filter(type -> type.simpleName().equals("RealView")).findFirst().orElseThrow();

        assertFalse(fake.hasFrameworkFacet("angular", "Component"));
        assertTrue(real.hasFrameworkFacet("angular", "Component"));
        assertTrue(real.hasStereotype("component"));
    }

    private static Map<String, Object> type(String name, String decoratorName, String module, String localAlias) {
        String importedName = "NgComponent".equals(localAlias) ? "Component" : localAlias;
        String rawImport = "@angular/core".equals(module)
                ? "import { Component as NgComponent } from '@angular/core';"
                : "import { Component } from 'custom-ui';";
        return Map.ofEntries(
                Map.entry("qualifiedName", name),
                Map.entry("simpleName", name),
                Map.entry("moduleName", "app"),
                Map.entry("relativePath", "src/app/" + name + ".ts"),
                Map.entry("packageName", "app"),
                Map.entry("kind", "CLASS"),
                Map.entry("decorators", List.of(Map.of(
                        "name", decoratorName,
                        "rawText", "@" + decoratorName + "()",
                        "arguments", Map.of()
                ))),
                Map.entry("modifiers", List.of()),
                Map.entry("members", List.of()),
                Map.entry("metadata", Map.of()),
                Map.entry("imports", List.of(Map.of(
                        "rawName", rawImport,
                        "qualifiedName", module + "." + importedName,
                        "alias", localAlias,
                        "wildcard", false,
                        "staticImport", false
                )))
        );
    }
}
