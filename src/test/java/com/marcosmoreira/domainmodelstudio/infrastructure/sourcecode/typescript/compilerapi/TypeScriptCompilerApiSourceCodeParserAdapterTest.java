package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeMetadataKeys;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeRelationKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeTypeKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportProgressListener;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class TypeScriptCompilerApiSourceCodeParserAdapterTest {
    @TempDir
    Path tempDir;

    @Test
    void realCompilerApiShouldBuildNeutralModelAndPreserveAngularAndApiSupplements() throws Exception {
        DefaultTypeScriptCompilerApiRuntimeLocator locator = new DefaultTypeScriptCompilerApiRuntimeLocator();
        var runtime = locator.locate(tempDir);
        Assumptions.assumeTrue(runtime.isPresent(), "Este test de integración requiere Node.js + módulo typescript resoluble.");

        Path file = Files.writeString(tempDir.resolve("product.service.ts"), """
                import { Injectable, inject } from '@angular/core';
                import { HttpClient } from '@angular/common/http';
                export interface Repository<T> { find(id: string): Promise<T>; }
                export class Product { id!: string; }
                export class ProductRepository {}
                export class CacheService {}
                export type ProductView = { product: Product; tags: string[]; };
                @Injectable({ providedIn: 'root' })
                export class ProductService implements Repository<Product> {
                  private readonly http = inject(HttpClient);
                  constructor(private repo: ProductRepository, readonly cache: CacheService) {}
                  find(id: string): Promise<Product> {
                    return this.http.get<Product>(`/api/products/${id}`) as any;
                  }
                }
                """);
        SourceLanguageVersion version = SourceLanguageVersion.hinted(
                SourceLanguage.TYPESCRIPT, runtime.orElseThrow().compilerVersion());
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(locator);
        var capability = parser.capabilityFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null));

        var project = parser.parse(new SourceCodeParseRequest(
                root,
                version,
                List.of(new SourceFileCandidate(file, Path.of("product.service.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                SourceCodeImportProgressListener.NONE,
                null,
                capability
        ));

        var service = project.types().stream().filter(type -> type.simpleName().equals("ProductService")).findFirst().orElseThrow();
        var alias = project.types().stream().filter(type -> type.simpleName().equals("ProductView")).findFirst().orElseThrow();
        assertEquals("typescript-compiler-api", service.metadata().get(ParsedCodeMetadataKeys.PARSER_ENGINE));
        assertEquals("HIGH", service.metadata().get(ParsedCodeMetadataKeys.PARSER_CONFIDENCE));
        assertTrue(service.sourceSpan().isKnown());
        assertTrue(service.stereotypes().contains("injectable"));
        assertEquals("GET /api/products/{id}", service.metadata().get(ParsedCodeMetadataKeys.API_CLIENT_ROUTES));
        assertEquals(ParsedCodeTypeKind.TYPE_ALIAS, alias.kind());
        assertEquals(2, alias.members().size());
        assertTrue(project.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.IMPLEMENTS
                && relation.targetTypeName().equals("Repository")));
        assertTrue(project.relations().stream().anyMatch(relation -> relation.kind() == ParsedCodeRelationKind.DEPENDENCY
                && relation.targetTypeName().equals("ProductRepository")));
        assertFalse(project.relations().stream().anyMatch(relation -> relation.targetTypeName().equals("T")),
                "Los parámetros genéricos de una letra no deben inventarse como tipos de dominio.");
        var memberKeys = service.members().stream().map(member -> member.kind() + "|" + member.name() + "|" + member.signature()).toList();
        assertEquals(memberKeys.size(), new HashSet<>(memberKeys).size(), "El suplemento no debe duplicar miembros AST.");
    }

    @Test
    void runtimeFailureShouldExecuteExplicitHeuristicFallbackInsteadOfReturningBlankProject() throws Exception {
        Path file = Files.writeString(tempDir.resolve("sample.ts"), "export class Sample { id!: string; }\n");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.3");
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiRuntime broken = new TypeScriptCompilerApiRuntime(
                "definitely-missing-node-executable", "v0", Path.of("missing-typescript.js"), "5.8.3");
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(
                ignored -> java.util.Optional.of(broken));
        var capability = parser.capabilityFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null));

        var project = parser.parse(new SourceCodeParseRequest(
                root,
                version,
                List.of(new SourceFileCandidate(file, Path.of("sample.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                SourceCodeImportProgressListener.NONE,
                null,
                capability
        ));

        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("Sample")));
        assertTrue(project.warnings().stream().anyMatch(warning -> warning.contains("fallback heurístico explícito")));
        assertEquals("typescript-structured-lexical-model-extractor",
                project.types().getFirst().metadata().get(ParsedCodeMetadataKeys.PARSER_ENGINE));
    }
    @Test
    void timeoutShouldFallBackHeuristicallyAndExposeStableFailureReason() throws Exception {
        Assumptions.assumeTrue(nodeAvailable(), "Este test requiere Node.js.");
        Path compiler = Files.writeString(tempDir.resolve("typescript-timeout.cjs"), """
                const until=Date.now()+5000;
                while(Date.now()<until){}
                module.exports={version:'5.8.3'};
                """);
        Path file = Files.writeString(tempDir.resolve("timeout-sample.ts"),
                "export class TimeoutSample { id!: string; }\n");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "5.8.3");
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir,
                SourceRootKind.FRONTEND, List.of(version));
        TypeScriptCompilerApiRuntime runtime = new TypeScriptCompilerApiRuntime(
                "node", "test", compiler, "5.8.3");
        TypeScriptCompilerApiExecutionPolicy executionPolicy = new TypeScriptCompilerApiExecutionPolicy(
                java.time.Duration.ofMillis(200), 128, 100, 1024 * 1024,
                1024 * 1024, 1024 * 1024, true, true);
        TypeScriptCompilerApiSourceCodeParserAdapter parser = new TypeScriptCompilerApiSourceCodeParserAdapter(
                ignored -> java.util.Optional.of(runtime), executionPolicy);
        var capability = parser.capabilityFor(new SourceCodeParserCapabilityRequest(
                SourceLanguage.TYPESCRIPT, version, root, null));

        var project = parser.parse(new SourceCodeParseRequest(
                root, version,
                List.of(new SourceFileCandidate(file, Path.of("timeout-sample.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                SourceCodeImportProgressListener.NONE, null, capability));

        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("TimeoutSample")));
        assertTrue(project.warnings().stream().anyMatch(warning -> warning.contains("[TIMEOUT]")));
    }

    private static boolean nodeAvailable() {
        try {
            Process process = new ProcessBuilder("node", "--version").start();
            return process.waitFor() == 0;
        } catch (Exception exception) {
            return false;
        }
    }

}
