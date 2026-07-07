package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.python;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParserPort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalParsingScope;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonAnalysisEnginePort;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.python.PythonEngineCapabilityPolicy;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.DefaultExecutableSemanticPluginRuntimeFactory;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.ParsedCodeProjectSemanticPlugin;
import com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.semantic.ParsedCodeProjectSemanticPluginPipeline;
import java.util.ArrayList;
import java.util.List;

/** Adaptador del motor Python v1: negocia capacidad y mapea AST real al modelo neutral. */
public final class PythonEngineContractSourceCodeParserAdapter implements SourceCodeParserPort {
    private final PythonAnalysisEnginePort engine;
    private final PythonEngineCapabilityPolicy capabilityPolicy;
    private final PythonAnalysisRequestFactory requestFactory;
    private final PythonAstPayloadMapper payloadMapper;
    private final ParsedCodeProjectSemanticPluginPipeline semanticPlugins;

    public PythonEngineContractSourceCodeParserAdapter() {
        this(new ExternalPythonAnalysisEngine(), new PythonEngineCapabilityPolicy());
    }

    public PythonEngineContractSourceCodeParserAdapter(
            PythonAnalysisEnginePort engine,
            PythonEngineCapabilityPolicy capabilityPolicy
    ) {
        this.engine = engine == null ? new ExternalPythonAnalysisEngine() : engine;
        this.capabilityPolicy = capabilityPolicy == null ? new PythonEngineCapabilityPolicy() : capabilityPolicy;
        this.requestFactory = new PythonAnalysisRequestFactory();
        this.payloadMapper = new PythonAstPayloadMapper();
        this.semanticPlugins = new ParsedCodeProjectSemanticPluginPipeline(
                new DefaultExecutableSemanticPluginRuntimeFactory().create()
                        .plugins(ParsedCodeProjectSemanticPlugin.class, SourceLanguage.PYTHON));
    }

    @Override
    public boolean supports(SourceLanguage language, SourceLanguageVersion version) {
        return capabilityFor(language, version).usableForRequestedMode();
    }

    @Override
    public SourceCodeIncrementalParsingScope incrementalParsingScope() {
        return SourceCodeIncrementalParsingScope.PARTITION;
    }

    @Override
    public SourceCodeParserBackendDescriptor backendDescriptor() {
        return descriptorFrom(engine.capability());
    }

    @Override
    public SourceCodeParserCapability capabilityFor(SourceLanguage language, SourceLanguageVersion version) {
        SourceLanguageVersion requested = version == null
                ? SourceLanguageVersion.flexible(language == null ? SourceLanguage.UNKNOWN : language)
                : version;
        if (language != SourceLanguage.PYTHON) {
            return new SourceCodeParserCapability(
                    contractDescriptor(), requested,
                    com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel.UNSUPPORTED,
                    "", false, List.of());
        }
        PythonEngineCapability engineCapability = engine.capability();
        var assessment = capabilityPolicy.assess(engineCapability, requested);
        List<String> findings = new ArrayList<>(engineCapability.findings());
        findings.addAll(assessment.findings());
        return new SourceCodeParserCapability(
                descriptorFrom(engineCapability),
                requested,
                assessment.level(),
                assessment.effectiveVersion(),
                assessment.level() == com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel.FULL,
                findings);
    }

    @Override
    public ParsedCodeProject parse(SourceCodeParseRequest request) {
        if (request == null) throw new IllegalArgumentException("La solicitud de parseo Python no puede ser nula.");
        SourceCodeParserCapability capability = capabilityFor(SourceLanguage.PYTHON, request.languageVersion());
        if (!capability.usableForRequestedMode()) {
            String detail = capability.findings().isEmpty() ? "" : " " + capability.findings().getFirst();
            throw new IllegalStateException("El backend Python no puede atender la solicitud." + detail);
        }
        var analysisRequest = requestFactory.from(request);
        var result = engine.analyze(analysisRequest);
        return semanticPlugins.enrich(payloadMapper.map(request, result));
    }

    private static SourceCodeParserBackendDescriptor descriptorFrom(PythonEngineCapability capability) {
        return new SourceCodeParserBackendDescriptor(
                "python-engine-protocol-v1",
                "Python AST Engine v1",
                capability.identity().engineVersion(),
                capability.identity().runtimeVersion(),
                SourceLanguage.PYTHON);
    }

    private static SourceCodeParserBackendDescriptor contractDescriptor() {
        return new SourceCodeParserBackendDescriptor(
                "python-engine-protocol-v1",
                "Python AST Engine v1",
                "1.0-contract",
                "",
                SourceLanguage.PYTHON);
    }
}
