package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

/**
 * Conserva una selección visual de relación mientras el inspector siga representando
 * la misma selección semántica. Evita que IDs proyectados se sustituyan durante render.
 */
public final class CanvasConnectorSelectionSyncGuard {
    private String semanticFingerprint = "";

    public void remember(String fingerprint) {
        semanticFingerprint = normalize(fingerprint);
    }

    public void release() {
        semanticFingerprint = "";
    }

    public boolean preserves(String currentFingerprint, InteractiveCanvasSelection selection) {
        return !semanticFingerprint.isBlank()
                && semanticFingerprint.equals(normalize(currentFingerprint))
                && selection != null
                && !selection.selectedConnectorIds().isEmpty();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }
}
