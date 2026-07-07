package com.marcosmoreira.domainmodelstudio.infrastructure.sourcecode.typescript.compilerapi;

import java.util.Locale;

/**
 * Política para decidir entre el source TypeScript y un output de declaración ya existente.
 *
 * <p>La política es deliberadamente pequeña: la GUI futura puede exponerla sin acoplarse
 * al proceso Node ni al modelo UML.</p>
 */
public enum TypeScriptDeclarationCoherencePolicy {
    /** Usa declarations frescas; redirige a source cuando faltan o están stale. */
    AUTO,
    /** Prefiere source siempre que exista y el tsconfig no deshabilite redirects. */
    SOURCE_FIRST,
    /** Prefiere outputs existentes aunque parezcan stale; solo redirige si faltan. */
    DECLARATION_FIRST;

    static TypeScriptDeclarationCoherencePolicy parse(String raw, TypeScriptDeclarationCoherencePolicy fallback) {
        if (raw == null || raw.isBlank()) return fallback;
        String normalized = raw.strip().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
        try {
            return valueOf(normalized);
        } catch (IllegalArgumentException exception) {
            return fallback;
        }
    }
}
