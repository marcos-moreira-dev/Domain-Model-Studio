package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceFileCandidate;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRootKind;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisEnginePort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisStatus;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapabilityPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineIdentity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineProtocol;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PythonAstParserIntegrationTest {

    @TempDir
    Path tempDir;

    @Test
    void selectableAstBackendMapsStructuralPayloadWithoutFrameworkAssumptions() throws Exception {
        Path file = Files.writeString(tempDir.resolve("model.py"), "class Customer:\n    pass\n");
        var version = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12");
        var root = new SourceRoot("py", "Python", tempDir, SourceRootKind.BACKEND, List.of(version));
        var adapter = new PythonEngineContractSourceCodeParserAdapter(astEngine(), new PythonEngineCapabilityPolicy());

        assertTrue(adapter.supports(SourceLanguage.PYTHON, version));
        assertEquals(SourceCodeParserCapabilityLevel.FULL, adapter.capabilityFor(SourceLanguage.PYTHON, version).level());

        var project = adapter.parse(new SourceCodeParseRequest(root, version,
                List.of(new SourceFileCandidate(file, Path.of("model.py"), SourceLanguage.PYTHON, root.id()))));

        assertEquals(1, project.types().size());
        assertEquals("Customer", project.types().getFirst().simpleName());
        assertTrue(project.types().getFirst().frameworkFacets().isEmpty());
    }

    private static PythonAnalysisEnginePort astEngine() {
        return new PythonAnalysisEnginePort() {
            private final PythonEngineIdentity identity = new PythonEngineIdentity(
                    PythonEngineProtocol.ENGINE_ID, "1.1.0-ast", "3.13.5",
                    PythonEngineProtocol.PROTOCOL_VERSION, PythonEngineProtocol.SCHEMA_VERSION);

            @Override
            public PythonEngineCapability capability() {
                return new PythonEngineCapability(identity, true, true, "3.10", "3.13",
                        Set.of("python-stdlib-ast", "classes"), false, false, List.of());
            }

            @Override
            public PythonAnalysisResult analyze(PythonAnalysisRequest request) {
                Map<String, Object> type = Map.ofEntries(
                        Map.entry("id", "python:model.Customer"), Map.entry("moduleId", "python-module:model"),
                        Map.entry("qualifiedName", "model.Customer"), Map.entry("simpleName", "Customer"),
                        Map.entry("kind", "CLASS"), Map.entry("relativePath", "model.py"), Map.entry("packageName", ""),
                        Map.entry("members", List.of()), Map.entry("annotations", List.of()), Map.entry("imports", List.of()),
                        Map.entry("modifiers", List.of()), Map.entry("stereotypes", List.of()), Map.entry("metadata", Map.of("language", "python")),
                        Map.entry("sourceSpan", Map.of("startLine", 1, "startColumn", 1, "endLine", 2, "endColumn", 9)),
                        Map.entry("confidence", "HIGH"));
                return new PythonAnalysisResult(request.requestId(), identity, PythonAnalysisStatus.SUCCESS, List.of(),
                        Map.of("modules", List.of(Map.of("id", "python-module:model", "qualifiedName", "model", "displayName", "model", "relativePath", "")),
                                "types", List.of(type), "relations", List.of()));
            }
        };
    }
}
