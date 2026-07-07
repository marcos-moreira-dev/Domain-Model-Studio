package com.marcosmoreira.domainmodelstudio.application.sourcecode.incremental;

import com.marcosmoreira.domainmodelstudio.application.sourcecode.ParsedCodeProject;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.SourceCodeParseRequest;
import com.marcosmoreira.domainmodelstudio.application.sourcecode.capability.SourceCodeParserCapability;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Frontera de caché por partición raíz/lenguaje/backend.
 *
 * <p>La implementación decide cómo fingerprintar archivos. El caso de uso conserva la normalización
 * global fuera del caché para recalcular relaciones multi-lenguaje después de cada combinación.</p>
 */
public interface SourceCodeIncrementalParseCachePort {
    SourceCodeCachedParse getOrCompute(
            SourceCodeParseRequest request,
            SourceCodeParserCapability capability,
            Supplier<ParsedCodeProject> loader
    );


    default SourceCodeSelectiveCachedParse getOrComputeFiles(
            SourceCodeParseRequest request,
            SourceCodeParserCapability capability,
            Function<SourceCodeParseRequest, ParsedCodeProject> loader
    ) {
        if (request == null) {
            throw new IllegalArgumentException("La solicitud incremental no puede ser nula.");
        }
        if (loader == null) {
            throw new IllegalArgumentException("El loader incremental no puede ser nulo.");
        }
        SourceCodeCachedParse cached = getOrCompute(request, capability, () -> loader.apply(request));
        return SourceCodeSelectiveCachedParse.partition(cached, request.files().size());
    }

    default void invalidateSourceRoot(String sourceRootId) {
        // Implementación opcional.
    }

    default void clear() {
        // Implementación opcional.
    }

    default SourceCodeIncrementalCacheStats stats() {
        return SourceCodeIncrementalCacheStats.empty();
    }

    static SourceCodeIncrementalParseCachePort disabled() {
        return new SourceCodeIncrementalParseCachePort() {
            @Override
            public SourceCodeCachedParse getOrCompute(
                    SourceCodeParseRequest request,
                    SourceCodeParserCapability capability,
                    Supplier<ParsedCodeProject> loader
            ) {
                return SourceCodeCachedParse.computed(loader.get());
            }
        };
    }
}
