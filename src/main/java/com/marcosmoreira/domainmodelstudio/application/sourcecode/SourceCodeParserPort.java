package com.marcosmoreira.domainmodelstudio.application.sourcecode;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserBackendDescriptor;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityLevel;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapabilityRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental.SourceCodeIncrementalParsingScope;
import java.util.List;

/** Puerto que desacopla el parser concreto de Java, TypeScript u otro lenguaje futuro. */
public interface SourceCodeParserPort {
    boolean supports(SourceLanguage language, SourceLanguageVersion version);

    /**
     * Identifica el backend real. Los adaptadores version-aware deben sobrescribirlo; el fallback
     * conserva compatibilidad binaria/fuente con parsers previos y de pruebas.
     */
    default SourceCodeParserBackendDescriptor backendDescriptor() {
        return SourceCodeParserBackendDescriptor.legacy(getClass());
    }

    /** Declara si el backend puede analizar archivos aislados sin perder su contrato semántico. */
    default SourceCodeIncrementalParsingScope incrementalParsingScope() {
        return SourceCodeIncrementalParsingScope.PARTITION;
    }

    /**
     * Evalúa capacidad con contexto de raíz/proyecto cuando el backend lo necesita.
     * Parsers existentes siguen funcionando porque el default delega al contrato histórico.
     */
    default SourceCodeParserCapability capabilityFor(SourceCodeParserCapabilityRequest request) {
        SourceCodeParserCapabilityRequest normalized = request == null
                ? SourceCodeParserCapabilityRequest.withoutProjectContext(SourceLanguage.UNKNOWN, null)
                : request;
        return capabilityFor(normalized.language(), normalized.version());
    }

    /**
     * Evalúa fidelidad para una versión. Un parser legado se considera PARTIAL porque su booleano
     * {@link #supports(SourceLanguage, SourceLanguageVersion)} no demuestra que aplique la sintaxis solicitada.
     */
    default SourceCodeParserCapability capabilityFor(SourceLanguage language, SourceLanguageVersion version) {
        SourceLanguage normalizedLanguage = language == null ? SourceLanguage.UNKNOWN : language;
        SourceLanguageVersion normalizedVersion = version == null
                ? SourceLanguageVersion.flexible(normalizedLanguage)
                : version;
        if (!supports(normalizedLanguage, normalizedVersion)) {
            return new SourceCodeParserCapability(backendDescriptor(), normalizedVersion,
                    SourceCodeParserCapabilityLevel.UNSUPPORTED, "", false,
                    List.of("El parser legado indicó que no soporta la solicitud."));
        }
        return new SourceCodeParserCapability(backendDescriptor(), normalizedVersion,
                SourceCodeParserCapabilityLevel.PARTIAL, normalizedVersion.versionHint(), false,
                List.of("Backend legado sin contrato version-aware; la versión solicitada no se puede certificar."));
    }

    ParsedCodeProject parse(SourceCodeParseRequest request);
}
