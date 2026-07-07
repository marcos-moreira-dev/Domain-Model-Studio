package com.marcosmoreira.domainmodelstudio.application.sourcecode.corpus;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.DetectSourceCompatibilityProfilesUseCase;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceDirectoryScanner;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.FileSystemSourceRootDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.compatibility.FileSystemSourceCompatibilityProfileDetector;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.java.JavaSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python.PythonEngineContractSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.TypeScriptSourceCodeParserAdapter;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi.TypeScriptCompilerApiSourceCodeParserAdapter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class Tanda046CompatibilityParityCorpusRegressionTest {

    @Test
    void everyOfficialCorpusCaseShouldPassAgainstTheRealPipeline() {
        var corpus = DefaultSourceCodeCompatibilityParityCorpus.create();
        var parser = parserUseCase();
        var auditor = new SourceCodeCorpusCaseAuditor();
        var results = new ArrayList<SourceCodeCorpusCaseResult>();

        for (var item : corpus.cases()) {
            Path fixture = Path.of("src/test/resources").resolve(item.fixturePath());
            assertTrue(Files.isDirectory(fixture), () -> "Fixture inexistente: " + fixture);
            results.add(auditor.audit(item, parser.parseDetailed(SourceCodeImportRequest.flexible(fixture))));
        }

        var report = new SourceCodeCorpusAuditReport(corpus.metadata().revision(), results);
        assertTrue(report.passed(), () -> new SourceCodeCorpusAuditReportFormatter().format(report));
    }

    private static SourceCodeProjectParserUseCase parserUseCase() {
        var rootDetector = new FileSystemSourceRootDetector();
        var compatibility = new DetectSourceCompatibilityProfilesUseCase(
                rootDetector,
                new FileSystemSourceCompatibilityProfileDetector());
        return new SourceCodeProjectParserUseCase(
                new FileSystemSourceDirectoryScanner(rootDetector),
                new SourceCodeParserRegistry(List.of(
                        new JavaSourceCodeParserAdapter(),
                        new PythonEngineContractSourceCodeParserAdapter(),
                        new TypeScriptCompilerApiSourceCodeParserAdapter(),
                        new TypeScriptSourceCodeParserAdapter())),
                new ParsedCodeProjectNormalizer(),
                compatibility);
    }
}
