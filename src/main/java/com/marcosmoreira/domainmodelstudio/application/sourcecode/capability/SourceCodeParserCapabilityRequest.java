package com.marcosmoreira.domainmodelstudio.application.sourcecode.capability;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguage;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceLanguageVersion;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceRoot;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.compatibility.SourceCompatibilityProfile;
import java.util.Optional;

/**
 * Contexto opcional para evaluar un backend de parsing contra una raíz real del proyecto.
 *
 * <p>Permite que backends externos —por ejemplo TypeScript Compiler API— descubran la toolchain
 * instalada junto al módulo sin contaminar el contrato neutral con detalles de Node/npm.</p>
 */
public record SourceCodeParserCapabilityRequest(
        SourceLanguage language,
        SourceLanguageVersion version,
        SourceRoot sourceRoot,
        SourceCompatibilityProfile compatibilityProfile
) {
    public SourceCodeParserCapabilityRequest {
        language = language == null ? SourceLanguage.UNKNOWN : language;
        version = version == null ? SourceLanguageVersion.flexible(language) : version;
    }

    public static SourceCodeParserCapabilityRequest of(
            SourceLanguage language,
            SourceLanguageVersion version,
            SourceRoot sourceRoot,
            SourceCompatibilityProfile compatibilityProfile
    ) {
        return new SourceCodeParserCapabilityRequest(language, version, sourceRoot, compatibilityProfile);
    }

    public static SourceCodeParserCapabilityRequest withoutProjectContext(
            SourceLanguage language,
            SourceLanguageVersion version
    ) {
        return new SourceCodeParserCapabilityRequest(language, version, null, null);
    }

    public Optional<SourceRoot> sourceRootOptional() {
        return Optional.ofNullable(sourceRoot);
    }

    public Optional<SourceCompatibilityProfile> compatibilityProfileOptional() {
        return Optional.ofNullable(compatibilityProfile);
    }
}
