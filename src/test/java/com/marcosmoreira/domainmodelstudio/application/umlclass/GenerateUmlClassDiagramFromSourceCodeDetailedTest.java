package com.marcosmoreira.domainmodelstudio.application.umlclass;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserExecutionStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemSourceCompatibilityProfileDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class GenerateUmlClassDiagramFromSourceCodeDetailedTest {

    @TempDir
    Path tempDir;

    @Test
    void detailedGenerationShouldKeepParserTraceNextToFinalUmlDocument() throws Exception {
        Files.writeString(tempDir.resolve("package.json"), """
                { "devDependencies": { "typescript": "5.5.4" } }
                """);
        Files.writeString(tempDir.resolve("tsconfig.json"), "{}");
        Files.writeString(tempDir.resolve("cliente.ts"), "export class Cliente { id!: string; }\n");

        FileSystemSourceRootDetector roots = new FileSystemSourceRootDetector();
        SourceCodeProjectParserUseCase parser = new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(roots),
                new SourceCodeParserRegistry(List.of(new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer(),
                new DetectSourceCompatibilityProfilesUseCase(
                        roots,
                        new FileSystemSourceCompatibilityProfileDetector())
        );
        GenerateUmlClassDiagramFromSourceCodeUseCase useCase =
                new GenerateUmlClassDiagramFromSourceCodeUseCase(parser, new SourceCodeToUmlClassDiagramMapper());

        SourceCodeUmlGenerationOutcome outcome = useCase.generateDetailed(SourceCodeImportRequest.flexible(tempDir));

        assertTrue(outcome.document().classes().stream().anyMatch(type -> type.displayName().equals("Cliente")));
        assertEquals("5.5.4", outcome.parseOutcome().parserExecutions().getFirst().requestedVersion());
        assertEquals(SourceCodeParserExecutionStatus.EXECUTED,
                outcome.parseOutcome().parserExecutions().getFirst().status());
        assertEquals(outcome.parseOutcome().project().types().size(), outcome.document().classes().size());
    }
}
