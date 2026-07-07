package com.marcosmoreira.domainmodelstudio.application.visual;

/** Extremo estable de una relación proyectada a nivel módulo o clase. */
public record UmlClassProjectionEndpoint(UmlClassProjectionEndpointKind kind, String id) {
    public UmlClassProjectionEndpoint {
        kind = kind == null ? UmlClassProjectionEndpointKind.CLASS : kind;
        id = id == null ? "" : id.strip();
        if (id.isBlank()) {
            throw new IllegalArgumentException("El extremo de proyección UML necesita id");
        }
    }

    public static UmlClassProjectionEndpoint module(String id) {
        return new UmlClassProjectionEndpoint(UmlClassProjectionEndpointKind.MODULE, id);
    }

    public static UmlClassProjectionEndpoint umlClass(String id) {
        return new UmlClassProjectionEndpoint(UmlClassProjectionEndpointKind.CLASS, id);
    }

    public String stableToken() {
        return (kind == UmlClassProjectionEndpointKind.MODULE ? "m:" : "c:") + id;
    }
}
