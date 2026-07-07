package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.umlclass.UmlSourceImportRenderProfile;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.List;
import java.util.Objects;

/** Estado de render respaldado por el editor UML activo. */
final class UmlClassViewModelRenderState implements UmlClassRenderState {
    private final UmlClassDiagramViewModel viewModel;

    UmlClassViewModelRenderState(UmlClassDiagramViewModel viewModel) {
        this.viewModel = Objects.requireNonNull(viewModel, "viewModel");
    }

    @Override public UmlModuleGroup moduleById(String id) {
        return viewModel.modules().stream().filter(module -> module.id().equals(id)).findFirst().orElse(null);
    }
    @Override public UmlClassNode classById(String id) {
        return viewModel.classes().stream().filter(node -> node.id().equals(id)).findFirst().orElse(null);
    }
    @Override public List<UmlModuleGroup> modules() { return List.copyOf(viewModel.modules()); }
    @Override public List<UmlClassNode> classesBeforeProjection() { return viewModel.classesBeforeMultiLevelProjection(); }
    @Override public boolean effectivelyCollapsed(String moduleId) { return viewModel.isModuleEffectivelyCollapsed(moduleId); }
    @Override public boolean manuallyCollapsed(String moduleId) { return viewModel.isModuleManuallyCollapsed(moduleId); }
    @Override public boolean manuallyExpanded(String moduleId) { return viewModel.isModuleManuallyExpanded(moduleId); }
    @Override public UmlClassSemanticZoomLevel semanticLevel() { return viewModel.semanticZoomLevel(); }
    @Override public UmlSourceImportRenderProfile renderProfile() { return viewModel.activeRenderProfile(); }
    @Override public UmlClassSourceSizeIndicatorSettings.Thresholds sourceSizeThresholds() {
        return UmlClassSourceSizeIndicatorSettings.shared().thresholds();
    }
}
