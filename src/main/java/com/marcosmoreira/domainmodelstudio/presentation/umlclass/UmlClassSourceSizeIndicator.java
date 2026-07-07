package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

/** Resultado visual de evaluar el tamaño físico de un archivo fuente asociado. */
record UmlClassSourceSizeIndicator(Level level, long physicalLines, String tooltip) {
    UmlClassSourceSizeIndicator {
        level = level == null ? Level.NONE : level;
        physicalLines = Math.max(-1L, physicalLines);
        tooltip = tooltip == null ? "" : tooltip.strip();
    }

    static UmlClassSourceSizeIndicator none() {
        return new UmlClassSourceSizeIndicator(Level.NONE, -1L, "");
    }

    boolean visible() {
        return level != Level.NONE;
    }

    enum Level {
        NONE,
        WARNING,
        CRITICAL
    }
}
