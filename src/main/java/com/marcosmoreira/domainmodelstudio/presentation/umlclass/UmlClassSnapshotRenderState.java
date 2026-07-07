package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.application.umlclass.UmlSourceImportRenderProfile;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.List;
import java.util.Objects;

/** Estado de render inmutable para PNG WYSIWYG 073. */
final class UmlClassSnapshotRenderState implements UmlClassRenderState {
    private final UmlClassVisualExportSnapshot snapshot;
    UmlClassSnapshotRenderState(UmlClassVisualExportSnapshot snapshot) {
        this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
    }

    @Override public UmlModuleGroup moduleById(String id) {
        return snapshot.modules().stream().filter(module -> module.id().equals(id)).findFirst().orElse(null);
    }
    @Override public UmlClassNode classById(String id) {
        return snapshot.classes().stream().filter(node -> node.id().equals(id)).findFirst().orElse(null);
    }
    @Override public List<UmlModuleGroup> modules() { return snapshot.modules(); }
    @Override public List<UmlClassNode> classesBeforeProjection() { return snapshot.classes(); }
    @Override public boolean effectivelyCollapsed(String moduleId) { return snapshot.collapsedModuleIds().contains(moduleId); }
    @Override public boolean manuallyCollapsed(String moduleId) { return snapshot.collapsedModuleIds().contains(moduleId); }
    @Override public boolean manuallyExpanded(String moduleId) { return false; }
    @Override public UmlClassSemanticZoomLevel semanticLevel() { return snapshot.semanticLevel(); }
    @Override public UmlSourceImportRenderProfile renderProfile() { return snapshot.renderProfile(); }
    @Override public UmlClassSourceSizeIndicatorSettings.Thresholds sourceSizeThresholds() {
        return new UmlClassSourceSizeIndicatorSettings.Thresholds(
                snapshot.visualThresholds().sourceLineWarning(),
                snapshot.visualThresholds().sourceLineCritical());
    }
}
