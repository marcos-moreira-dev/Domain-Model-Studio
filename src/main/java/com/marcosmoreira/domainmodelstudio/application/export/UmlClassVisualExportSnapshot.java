package com.marcosmoreira.domainmodelstudio.application.export;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectedRelation;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UmlSourceImportRenderProfile;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.style.DiagramStyleSheet;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.List;
import java.util.Set;

/**
 * Snapshot inmutable de la realidad visual UML que se exportará.
 *
 * <p>Contiene exactamente nodos materializados, conectores proyectados 072 y rutas ya
 * decididas. Ningún exportador debe recalcular layout a partir del documento completo.</p>
 */
public record UmlClassVisualExportSnapshot(
        String title,
        String scopeLabel,
        UmlClassVisualExportMode mode,
        UmlClassSemanticZoomLevel semanticLevel,
        UmlSourceImportRenderProfile renderProfile,
        UmlClassVisualThresholds visualThresholds,
        List<UmlModuleGroup> modules,
        List<UmlClassNode> classes,
        List<UmlClassProjectedRelation> relations,
        Set<String> collapsedModuleIds,
        DiagramStyleSheet styleSheet,
        DiagramLayout layout,
        UmlClassVisualExportPreview preview
) {
    public UmlClassVisualExportSnapshot {
        title = title == null || title.isBlank() ? "Diagrama UML de clases" : title.strip();
        scopeLabel = scopeLabel == null || scopeLabel.isBlank() ? "Vista actual" : scopeLabel.strip();
        mode = mode == null ? UmlClassVisualExportMode.CURRENT_VIEW : mode;
        semanticLevel = semanticLevel == null ? UmlClassSemanticZoomLevel.DETAIL : semanticLevel;
        renderProfile = renderProfile == null ? UmlSourceImportRenderProfile.safeDefault() : renderProfile;
        visualThresholds = visualThresholds == null ? UmlClassVisualThresholds.defaults() : visualThresholds;
        modules = List.copyOf(modules == null ? List.of() : modules);
        classes = List.copyOf(classes == null ? List.of() : classes);
        relations = List.copyOf(relations == null ? List.of() : relations);
        collapsedModuleIds = Set.copyOf(collapsedModuleIds == null ? Set.of() : collapsedModuleIds);
        styleSheet = styleSheet == null ? DiagramStyleSheet.defaults() : styleSheet;
        if (layout == null) {
            throw new IllegalArgumentException("El snapshot exportable necesita un layout congelado");
        }
        if (preview == null) {
            throw new IllegalArgumentException("El snapshot exportable necesita preview");
        }
    }
}
