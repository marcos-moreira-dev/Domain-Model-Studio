package com.marcosmoreira.domainmodelstudio.application.sourcecode.semantic;

/** Estado auditable de una afirmación estructural antes de convertirla en UML. */
public enum SourceCodeSemanticAssertionStatus {
    /** Evidencia explícita y suficiente desde lenguaje o framework certificado. */
    CONFIRMED,
    /** Señal útil, pero no suficiente para tratarla como relación UML normal por defecto. */
    CANDIDATE,
    /** La señal existe, pero no fue posible resolverla de forma confiable. */
    UNRESOLVED,
    /** Señal reconocida como irrelevante para un diagrama de clases. */
    IGNORED
}
