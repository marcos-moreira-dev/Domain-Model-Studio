package com.marcosmoreira.domainmodelstudio.application.visual;

/** Familia semántica usada solo para ordenar visualmente clases sin inventar certeza de dominio. */
enum UmlClassSemanticRole {
    CONTRACT(0),
    BASE(5),
    CONTROLLER(10),
    APPLICATION(20),
    SERVICE(22),
    COMPONENT(24),
    DTO(30),
    MAPPER(32),
    UNKNOWN(35),
    DOMAIN(40),
    REPOSITORY(50),
    INFRASTRUCTURE(60);

    private final int layoutRank;

    UmlClassSemanticRole(int layoutRank) {
        this.layoutRank = layoutRank;
    }

    int layoutRank() {
        return layoutRank;
    }
}
