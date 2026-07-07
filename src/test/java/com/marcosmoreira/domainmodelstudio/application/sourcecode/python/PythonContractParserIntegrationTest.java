package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProjectNormalizer;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeImportRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeProjectParserUseCase;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceScanResult;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python.PythonEngineContractSourceCodeParserAdapter;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PythonContractParserIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void contractBackendExplainsUnavailableStructuralExtractionWithoutInventingTypes() throws Exception {
        Path file = Files.writeString(tempDir.resolve("model.py"), "class Customer:\n    pass\n");
        SourceLanguageVersion version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12");
        SourceRoot root = new SourceRoot("python-root", "Python", tempDir, SourceRootKind.BACKEND, List.of(version));
        SourceScanResult scan = new SourceScanResult(
                List.of(root),
                List.of(new SourceFileCandidate(file, Path.of("model.py"), SourceLanguage.PYTHON, root.id())),
                List.of(),
                List.of());
        var adapter = new PythonEngineContractSourceCodeParserAdapter(contractOnlyEngine(), new PythonEngineCapabilityPolicy());
        var useCase = new SourceCodeProjectParserUseCase(
                ignored -> scan,
                new SourceCodeParserRegistry(List.of(adapter)),
                new ParsedCodeProjectNormalizer());

        var project = useCase.parse(SourceCodeImportRequest.flexible(tempDir));

        assertTrue(project.types().isEmpty());
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("no puede atender Python 3.12")));
        assertTrue(project.warnings().stream().anyMatch(value -> value.contains("extracción estructural")));
    }

    private static PythonAnalysisEnginePort contractOnlyEngine() {
        return new PythonAnalysisEnginePort() {
            @Override
            public PythonEngineCapability capability() {
                return new PythonEngineCapability(
                        new PythonEngineIdentity(PythonEngineProtocol.ENGINE_ID, "1.0", "3.12.4",
                                PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION),
                        true, false, "", "", Set.of("versioned-protocol-v1"), false, false, List.of());
            }

            @Override
            public PythonAnalysisResult analyze(PythonAnalysisRequest request) {
                throw new UnsupportedOperationException();
            }
        };
    }
}
