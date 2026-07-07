package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import java.util.List;
import java.util.Optional;

/** Solicitud específica que un adaptador de lenguaje recibe para parsear archivos fuente. */
public record SourceCodeParseRequest(
        SourceRoot sourceRoot,
        SourceLanguageVersion languageVersion,
        List<SourceFileCandidate> files,
        SourceCodeImportProgressListener progressListener,
        SourceCompatibilityProfile compatibilityProfile,
        SourceCodeParserCapability parserCapability
) {
    public SourceCodeParseRequest {
        if (sourceRoot == null) {
            throw new IllegalArgumentException("La raíz fuente a parsear no puede ser nula.");
        }
        languageVersion = languageVersion == null
                ? SourceLanguageVersion.flexible(SourceLanguage.UNKNOWN)
                : languageVersion;
        files = List.copyOf(files == null ? List.of() : files);
        progressListener = progressListener == null ? SourceCodeImportProgressListener.NONE : progressListener;
    }

    public SourceCodeParseRequest(
            SourceRoot sourceRoot,
            SourceLanguageVersion languageVersion,
            List<SourceFileCandidate> files,
            SourceCodeImportProgressListener progressListener
    ) {
        this(sourceRoot, languageVersion, files, progressListener, null, null);
    }

    public SourceCodeParseRequest(
            SourceRoot sourceRoot,
            SourceLanguageVersion languageVersion,
            List<SourceFileCandidate> files
    ) {
        this(sourceRoot, languageVersion, files, SourceCodeImportProgressListener.NONE, null, null);
    }

    public Optional<SourceCompatibilityProfile> compatibilityProfileOptional() {
        return Optional.ofNullable(compatibilityProfile);
    }

    public Optional<SourceCodeParserCapability> parserCapabilityOptional() {
        return Optional.ofNullable(parserCapability);
    }
}
