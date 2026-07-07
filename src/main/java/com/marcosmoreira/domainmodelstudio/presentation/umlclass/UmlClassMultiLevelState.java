package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjection;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassMultiLevelProjectionPolicy;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomPolicy;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.SimpleObjectProperty;

/** Estado efímero de proyección multinivel y overrides manuales de semantic zoom. */
final class UmlClassMultiLevelState {
    private final UmlClassMultiLevelProjectionPolicy projectionPolicy = new UmlClassMultiLevelProjectionPolicy();
    private final UmlClassSemanticZoomPolicy zoomPolicy = new UmlClassSemanticZoomPolicy();
    private final ObjectProperty<UmlClassSemanticZoomLevel> zoomLevel =
            new SimpleObjectProperty<>(UmlClassSemanticZoomLevel.DETAIL);
    private final LinkedHashSet<String> manuallyExpandedModuleIds = new LinkedHashSet<>();
    private UmlClassDiagramFilterResult filtered = UmlClassDiagramFilterResult.empty();
    private UmlClassMultiLevelProjection projection =
            UmlClassMultiLevelProjection.empty(UmlClassSemanticZoomLevel.DETAIL);

    ObjectProperty<UmlClassSemanticZoomLevel> zoomLevelProperty() { return zoomLevel; }
    UmlClassSemanticZoomLevel zoomLevel() { return zoomLevel.get(); }

    boolean updateZoomFactor(double zoomFactor) {
        UmlClassSemanticZoomLevel updated = zoomPolicy.levelFor(zoomFactor);
        if (updated == zoomLevel.get()) return false;
        zoomLevel.set(updated);
        return true;
    }

    UmlClassMultiLevelProjection project(UmlClassDiagramFilterResult filteredResult, Set<String> collapsedModuleIds) {
        filtered = filteredResult == null ? UmlClassDiagramFilterResult.empty() : filteredResult;
        pruneExpansionOverrides(filtered.modules().stream().map(module -> module.id()).collect(java.util.stream.Collectors.toSet()));
        projection = projectionPolicy.project(filtered.modules(), filtered.classes(), filtered.relations(),
                collapsedModuleIds, manuallyExpandedModuleIds, zoomLevel());
        return projection;
    }

    boolean isEffectivelyCollapsed(String moduleId) {
        String normalized = normalize(moduleId);
        return !normalized.isBlank() && projection.effectiveCollapsedModuleIds().contains(normalized);
    }

    boolean isManuallyExpanded(String moduleId) {
        String normalized = normalize(moduleId);
        return !normalized.isBlank() && manuallyExpandedModuleIds.contains(normalized);
    }

    void setManuallyExpanded(String moduleId, boolean expanded) {
        String normalized = normalize(moduleId);
        if (normalized.isBlank()) return;
        if (expanded) manuallyExpandedModuleIds.add(normalized); else manuallyExpandedModuleIds.remove(normalized);
    }

    void expandAll(Set<String> moduleIds) {
        if (moduleIds != null) moduleIds.stream().map(UmlClassMultiLevelState::normalize)
                .filter(id -> !id.isBlank()).forEach(manuallyExpandedModuleIds::add);
    }

    void clearManualExpansions() { manuallyExpandedModuleIds.clear(); }
    List<UmlClassNode> filteredClasses() { return filtered.classes(); }
    UmlClassMultiLevelProjection currentProjection() { return projection; }
    Set<String> manuallyExpandedModuleIds() { return Set.copyOf(manuallyExpandedModuleIds); }

    void reset() {
        filtered = UmlClassDiagramFilterResult.empty();
        projection = UmlClassMultiLevelProjection.empty(UmlClassSemanticZoomLevel.DETAIL);
        manuallyExpandedModuleIds.clear();
        zoomLevel.set(UmlClassSemanticZoomLevel.DETAIL);
    }

    private void pruneExpansionOverrides(Set<String> visibleModuleIds) {
        manuallyExpandedModuleIds.removeIf(id -> !visibleModuleIds.contains(id));
    }

    private static String normalize(String value) { return value == null ? "" : value.strip(); }
}
