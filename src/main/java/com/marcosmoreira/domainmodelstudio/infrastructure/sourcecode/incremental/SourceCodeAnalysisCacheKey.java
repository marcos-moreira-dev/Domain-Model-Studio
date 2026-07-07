package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;

/** Identidad completa de una partición cacheable del análisis de código. */
record SourceCodeAnalysisCacheKey(
        String sourceRootId,
        String sourceRootLocation,
        SourceLanguage language,
        String requestedVersion,
        String backendId,
        String backendVersion,
        String capabilityFingerprint,
        String profileFingerprint,
        String fileSetFingerprint
) {
    SourceCodeAnalysisCacheKey {
        sourceRootId = normalize(sourceRootId);
        sourceRootLocation = normalize(sourceRootLocation);
        language = language == null ? SourceLanguage.UNKNOWN : language;
        requestedVersion = normalize(requestedVersion);
        backendId = normalize(backendId);
        backendVersion = normalize(backendVersion);
        capabilityFingerprint = normalize(capabilityFingerprint);
        profileFingerprint = normalize(profileFingerprint);
        fileSetFingerprint = normalize(fileSetFingerprint);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
