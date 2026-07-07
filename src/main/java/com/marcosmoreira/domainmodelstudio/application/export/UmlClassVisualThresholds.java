package com.marcosmoreira.domainmodelstudio.application.export;

/** Umbrales visuales congelados para que un snapshot 073 no dependa de preferencias mutables. */
public record UmlClassVisualThresholds(int sourceLineWarning, int sourceLineCritical) {
    public static final int DEFAULT_WARNING = 500;
    public static final int DEFAULT_CRITICAL = 800;

    public UmlClassVisualThresholds {
        sourceLineWarning = Math.max(1, sourceLineWarning);
        sourceLineCritical = Math.max(sourceLineWarning + 1, sourceLineCritical);
    }

    public static UmlClassVisualThresholds defaults() {
        return new UmlClassVisualThresholds(DEFAULT_WARNING, DEFAULT_CRITICAL);
    }
}
