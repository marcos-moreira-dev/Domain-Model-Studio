package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SourceCodeProjectParserCapabilityTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldParsePartialBackendButExposeSingleActionableCapabilityWarning() throws Exception {
        Path file = Files.writeString(tempDir.resolve("pedido.ts"), "export class Pedido { id!: string; }\n");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.TYPESCRIPT, "6.0");
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir, SourceRootKind.FRONTEND, List.of(version));
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(
                new SourceFileCandidate(file, Path.of("pedido.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer());

        ParsedCodeProject project = useCase.parse(SourceCodeImportRequest.flexible(tempDir));

        assertTrue(project.types().stream().anyMatch(type -> type.simpleName().equals("Pedido")));
        assertTrue(project.warnings().stream().anyMatch(warning -> warning.contains("Análisis partial de TypeScript")),
                () -> "Debe explicitar fidelidad parcial: " + project.warnings());
    }

    @Test
    void strictUnknownVersionShouldBeRejectedWithoutPretendingParserSupport() throws Exception {
        Path file = Files.writeString(tempDir.resolve("future.ts"), "export class Future {}\n");
        SourceLanguageVersion version = new SourceLanguageVersion(SourceLanguage.TYPESCRIPT, "7.0", true);
        SourceRoot root = new SourceRoot("frontend", "Frontend", tempDir, SourceRootKind.FRONTEND, List.of(version));
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(
                new SourceFileCandidate(file, Path.of("future.ts"), SourceLanguage.TYPESCRIPT, root.id())),
                List.of(), List.of());
        SourceCodeProjectParserUseCase useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer());

        ParsedCodeProject project = useCase.parse(SourceCodeImportRequest.flexible(tempDir));

        assertTrue(project.types().isEmpty());
        assertTrue(project.warnings().stream().anyMatch(warning -> warning.contains("no puede atender TypeScript 7.0")),
                () -> "Debe explicar el rechazo versionado: " + project.warnings());
    }
}
