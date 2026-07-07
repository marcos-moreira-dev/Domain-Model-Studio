package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Nivel de soporte estructural que DMS declara para una tecnología detectada. */
public enum SourceCodeSemanticSupportLevel {
    /** DMS puede enriquecer estructura de clases con reglas certificadas. */
    STRUCTURAL_SEMANTICS_SUPPORTED,
    /** DMS detecta la tecnología, pero solo aplicará semántica estándar del lenguaje. */
    DETECTED_GENERIC_ONLY,
    /** La tecnología se reconoce y no se espera impacto estructural de clases. */
    STRUCTURAL_IMPACT_NOT_EXPECTED,
    /** Hay señales de posible DSL estructural sin soporte certificado. */
    UNKNOWN_POTENTIAL_STRUCTURAL_IMPACT
}
