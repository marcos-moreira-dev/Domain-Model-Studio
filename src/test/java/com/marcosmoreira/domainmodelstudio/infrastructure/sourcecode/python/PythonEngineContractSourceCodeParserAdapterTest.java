package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserRegistry;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalParsingScope;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisEnginePort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisResult;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapabilityPolicy;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineIdentity;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineProtocol;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PythonEngineContractSourceCodeParserAdapterTest {

    @Test
    void registryCanExplainContractBackendWithoutSelectingItAsParser() {
        var adapter = new PythonEngineContractSourceCodeParserAdapter(contractOnlyEngine(), new PythonEngineCapabilityPolicy());
        var registry = new SourceCodeParserRegistry(List.of(adapter));
        var requested = SourceLanguageVersion.hinted(SourceLanguage.PYTHON, "3.12");

        assertTrue(registry.selectionFor(SourceLanguage.PYTHON, requested).isEmpty());
        var capability = registry.bestCapabilityFor(SourceLanguage.PYTHON, requested).orElseThrow();
        assertEquals(SourceCodeParserCapabilityLevel.UNSUPPORTED, capability.level());
        assertTrue(capability.findings().stream().anyMatch(value -> value.contains("extracción estructural")));
    }

    @Test
    void externalPythonBackendUsesPartitionScopeToAvoidOneWorkerProcessPerFile() {
        var adapter = new PythonEngineContractSourceCodeParserAdapter(contractOnlyEngine(), new PythonEngineCapabilityPolicy());

        assertEquals(SourceCodeIncrementalParsingScope.PARTITION, adapter.incrementalParsingScope());
    }

    @Test
    void adapterNeverClaimsSupportForAnotherLanguage() {
        var adapter = new PythonEngineContractSourceCodeParserAdapter(contractOnlyEngine(), new PythonEngineCapabilityPolicy());

        assertFalse(adapter.supports(SourceLanguage.JAVA, SourceLanguageVersion.hinted(SourceLanguage.JAVA, "21")));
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
