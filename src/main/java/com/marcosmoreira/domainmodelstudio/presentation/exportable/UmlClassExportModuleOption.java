package com.marcosmoreira.domainmodelstudio.presentation.exportable;

/** Opción de paquete/módulo visible en el selector de exportación 073. */
public record UmlClassExportModuleOption(String id, String displayName) {
    public UmlClassExportModuleOption {
        id = id == null ? "" : id.strip();
        displayName = displayName == null || displayName.isBlank() ? id : displayName.strip();
    }
    @Override public String toString() { return displayName; }
}
