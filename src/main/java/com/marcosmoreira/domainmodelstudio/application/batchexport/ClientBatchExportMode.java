package com.marcosmoreira.domainmodelstudio.application.batchexport;

/** Modo de salida para exportar todos los proyectos abiertos. */
public enum ClientBatchExportMode {
    FINAL_DELIVERABLES_FLAT(
            "Solo entregables finales",
            "Genera PNG y PDF disponibles en una sola carpeta raíz, sin editables ni subcarpetas por proyecto."),
    FINAL_DELIVERABLES_BY_PROJECT(
            "Entregables finales por carpeta",
            "Genera solo PNG y PDF disponibles, organizados en una carpeta por proyecto."),
    COMPLETE_PACKAGE(
            "Paquete completo",
            "Genera input, editables, Markdown/SVG/PDF/PNG de salida y manifiestos técnicos."),
    EDITABLES_ONLY(
            "Solo editables",
            "Genera archivos .dms, Markdown y SVG cuando apliquen, sin PNG/PDF finales.");

    private final String displayName;
    private final String description;

    ClientBatchExportMode(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String displayName() {
        return displayName;
    }

    public String description() {
        return description;
    }

    public boolean flatOutput() {
        return this == FINAL_DELIVERABLES_FLAT;
    }

    public boolean finalDeliverablesOnly() {
        return this == FINAL_DELIVERABLES_FLAT || this == FINAL_DELIVERABLES_BY_PROJECT;
    }

    public boolean completePackage() {
        return this == COMPLETE_PACKAGE;
    }

    public boolean editablesOnly() {
        return this == EDITABLES_ONLY;
    }

    @Override
    public String toString() {
        return displayName;
    }
}
