package com.marcosmoreira.domainmodelstudio.application.export;

/** Proyección explícita que el usuario puede congelar para exportar UML Clases. */
public enum UmlClassVisualExportMode {
    CURRENT_VIEW("Vista actual"),
    SELECTION("Selección"),
    MODULE("Paquete / módulo"),
    COMPLETE_DIAGRAM("Diagrama completo"),
    FIXED_SEMANTIC_LEVEL("Nivel semántico fijado");

    private final String displayName;

    UmlClassVisualExportMode(String displayName) {
        this.displayName = displayName;
    }

    public String displayName() {
        return displayName;
    }
}
