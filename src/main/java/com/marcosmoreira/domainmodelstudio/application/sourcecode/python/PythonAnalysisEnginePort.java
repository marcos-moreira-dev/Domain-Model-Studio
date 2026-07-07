package com.marcosmoreira.domainmodelstudio.application.sourcecode.python;

/** Puerto neutral para un worker Python local y versionado. */
public interface PythonAnalysisEnginePort {
    PythonEngineCapability capability();

    PythonAnalysisResult analyze(PythonAnalysisRequest request);
}
