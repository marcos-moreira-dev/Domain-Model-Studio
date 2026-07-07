package com.marcosmoreira.domainmodelstudio.application.sourcecode;

/**
 * Contrato de alcance práctico para importación desde repositorios.
 *
 * <p>DMS no promete escala ilimitada ni publica un número mágico de archivos: está orientado a
 * repositorios de tamaño moderado. Cuando una raíz deja de resultar práctica, la operación debe
 * poder cancelarse y el usuario puede elegir una raíz más específica.</p>
 */
public final class SourceRepositoryPracticalScopePolicy {

    public static final String USER_GUIDANCE =
            "Domain Model Studio está orientado a repositorios de tamaño moderado; "
                    + "si esta raíz no resulta práctica, cancela la operación o elige una raíz más específica.";

    private SourceRepositoryPracticalScopePolicy() {
    }
}
