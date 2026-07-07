package com.marcosmoreira.domainmodelstudio.application.export;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;

/** Solicitud inmutable de proyección exportable UML Clases. */
public record UmlClassVisualExportRequest(
        UmlClassVisualExportMode mode,
        String moduleId,
        UmlClassSemanticZoomLevel semanticLevel
) {
    public UmlClassVisualExportRequest {
        mode = mode == null ? UmlClassVisualExportMode.CURRENT_VIEW : mode;
        moduleId = moduleId == null ? "" : moduleId.strip();
        semanticLevel = semanticLevel == null ? UmlClassSemanticZoomLevel.DETAIL : semanticLevel;
    }

    public static UmlClassVisualExportRequest currentView() {
        return new UmlClassVisualExportRequest(
                UmlClassVisualExportMode.CURRENT_VIEW,
                "",
                UmlClassSemanticZoomLevel.DETAIL);
    }

    public static UmlClassVisualExportRequest module(String moduleId) {
        return new UmlClassVisualExportRequest(
                UmlClassVisualExportMode.MODULE,
                moduleId,
                UmlClassSemanticZoomLevel.DETAIL);
    }

    public static UmlClassVisualExportRequest fixedLevel(UmlClassSemanticZoomLevel level) {
        return new UmlClassVisualExportRequest(
                UmlClassVisualExportMode.FIXED_SEMANTIC_LEVEL,
                "",
                level);
    }
}
