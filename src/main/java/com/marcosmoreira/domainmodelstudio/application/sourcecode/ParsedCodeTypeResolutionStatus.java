package com.marcosmoreira.domainmodelstudio.application.sourcecode;

/** Resultado semántico de intentar resolver una referencia de tipo contra el proyecto parseado. */
public enum ParsedCodeTypeResolutionStatus {
    RESOLVED("resolved"),
    AMBIGUOUS("ambiguous"),
    UNRESOLVED("unresolved"),
    EXTERNAL("external");

    private final String id;

    ParsedCodeTypeResolutionStatus(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }
}
