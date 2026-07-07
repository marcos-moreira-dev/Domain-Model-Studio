package com.marcosmoreira.domainmodelstudio.application.visual;

/**
 * Nivel semántico de representación para un UML de clases grande.
 *
 * <p>No cambia el modelo ni el layout persistido. Solo define cuánto detalle
 * conviene materializar en el lienzo para el zoom actual.</p>
 */
public enum UmlClassSemanticZoomLevel {
    /** Mapa de módulos: los módulos actúan como nodos agregados. */
    OVERVIEW,
    /** Estructura de clases: identidad y tipo sin listas de miembros. */
    STRUCTURE,
    /** Detalle UML: miembros visibles según el perfil de render activo. */
    DETAIL;

    public boolean showsMembers() {
        return this == DETAIL;
    }

    public boolean autoCollapsesModules() {
        return this == OVERVIEW;
    }
}
