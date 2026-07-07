package com.marcosmoreira.domainmodelstudio.application.sourcecode;

/** Etapas estables del pipeline pesado de importación desde código fuente. */
public enum SourceCodeImportStage {
    DISCOVERING_SOURCES("Descubriendo raíces y archivos", 0.04),
    READING_MANIFEST("Leyendo manifiesto", 0.12),
    ANALYZING_CODE("Analizando código", 0.25),
    ENRICHING_NEUTRAL_MODEL("Enriqueciendo modelo neutral", 0.48),
    BUILDING_UML("Construyendo UML", 0.62),
    CALCULATING_LAYOUT("Calculando layout", 0.76),
    PREPARING_SEMANTIC_PROJECTION("Preparando proyección semántica", 0.90),
    PUBLISHING_RENDER("Publicando render", 0.97);

    private final String displayName;
    private final double progress;

    SourceCodeImportStage(String displayName, double progress) {
        this.displayName = displayName;
        this.progress = progress;
    }

    public String displayName() {
        return displayName;
    }

    public double progress() {
        return progress;
    }
}
