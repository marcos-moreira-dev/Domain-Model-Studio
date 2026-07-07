package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptAngularSemanticProvenanceTest {
    private final TypeScriptSourceCodeParserAdapter parser = new TypeScriptSourceCodeParserAdapter();

    @TempDir
    Path tempDir;

    @Test
    void shouldRequireAngularCoreOriginAndRejectSameNamedCustomDecorator() throws Exception {
        ParsedCodeProject result = parse("mixed.ts", """
                import { Component } from 'custom-ui';

                @Component({ selector: 'fake-view' })
                export class FakeView {}
                """);

        var fake = result.types().stream().filter(type -> type.simpleName().equals("FakeView"))
                .findFirst().orElseThrow();
        assertFalse(fake.hasFrameworkFacet("angular", "Component"));
        assertFalse(fake.hasStereotype("component"));
        assertFalse(fake.metadata().containsKey(ParsedCodeMetadataKeys.FRAMEWORK_HINT));
    }

    @Test
    void shouldSupportAliasedAndNamespaceAngularCoreDecorators() throws Exception {
        ParsedCodeProject result = parse("angular.ts", """
                import {
                    Component as NgComponent,
                    Injectable as NgInjectable
                } from '@angular/core';
                import * as ng from '@angular/core';

                @NgComponent({ selector: 'app-view' })
                export class ViewComponent {}

                @NgInjectable({ providedIn: 'root' })
                export class DataGateway {}

                @ng.Directive({ selector: '[track]' })
                export class TrackDirective {}
                """);

        var component = result.types().stream().filter(type -> type.simpleName().equals("ViewComponent"))
                .findFirst().orElseThrow();
        var injectable = result.types().stream().filter(type -> type.simpleName().equals("DataGateway"))
                .findFirst().orElseThrow();
        var directive = result.types().stream().filter(type -> type.simpleName().equals("TrackDirective"))
                .findFirst().orElseThrow();

        assertTrue(component.hasFrameworkFacet("angular", "Component"));
        assertTrue(component.hasStereotype("component"));
        assertTrue(injectable.hasFrameworkFacet("angular", "Injectable"));
        assertTrue(injectable.hasStereotype("injectable"));
        assertFalse(injectable.hasStereotype("service"), "@Injectable expresa DI; no prueba un rol de servicio.");
        assertTrue(directive.hasFrameworkFacet("angular", "Directive"));
        assertTrue("DECORATOR".equals(component.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_EVIDENCE_KIND)));
        assertTrue("STRUCTURAL_SEMANTICS_SUPPORTED".equals(
                component.metadata().get(ParsedCodeMetadataKeys.SEMANTIC_SUPPORT_LEVEL)));
        assertTrue("@angular/core".equals(component.metadata().get("angular.decoratorImportSource")));
    }

    private ParsedCodeProject parse(String filename, String source) throws Exception {
        Path sourceFile = Files.createDirectories(tempDir.resolve("src/app")).resolve(filename);
        Files.writeString(sourceFile, source);
        SourceRoot root = new SourceRoot("frontend-typescript", "Frontend TypeScript", tempDir, SourceRootKind.FRONTEND,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.TYPESCRIPT)));
        SourceFileCandidate candidate = new SourceFileCandidate(sourceFile, tempDir.relativize(sourceFile),
                SourceLanguage.TYPESCRIPT, root.id());
        return parser.parse(new SourceCodeParseRequest(root,
                SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.x"), List.of(candidate)));
    }
}
