package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda058ParseOutcomeScanRetentionTest {

    @Test
    void parserOutcomeRetainsTheExactScanSnapshotUsedForNeutralModel() {
        Path rootPath = Path.of("build", "scan-retention").toAbsolutePath().normalize();
        SourceRoot root = new SourceRoot(
                "root", "Root", rootPath, SourceRootKind.SHARED,
                List.of(SourceLanguageVersion.flexible(SourceLanguage.JAVA)));
        SourceFileCandidate file = new SourceFileCandidate(
                rootPath.resolve("App.java"), Path.of("App.java"), SourceLanguage.JAVA, root.id());
        SourceScanResult scan = new SourceScanResult(List.of(root), List.of(file), List.of(), List.of());
        SourceCodeProjectParserUseCase parser = new SourceCodeProjectParserUseCase(
                request -> scan,
                new SourceCodeParserRegistry(List.of()),
                new ParsedCodeProjectNormalizer());

        SourceCodeParseOutcome outcome = parser.parseDetailed(SourceCodeImportRequest.flexible(rootPath));

        assertEquals(scan, outcome.scanResult());
        assertEquals(List.of(file), outcome.scanResult().files());
    }
}
