package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import static com.marcosmoreira.domainmodelstudio.presentation.umlclass.UmlClassCanvasElementIds.RELATION_PREFIX;
import static com.marcosmoreira.domainmodelstudio.presentation.umlclass.UmlClassCanvasElementIds.rawIdAfterPrefix;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.SelectedBendPoint;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/** Aplica ediciones manuales de puntos UML sin refrescos intermedios. */
final class UmlClassBendPointBatchEditor {
    private final UmlClassDiagramViewModel viewModel;
    private final Function<String, Optional<ConnectorLayout>> visibleLayout;

    UmlClassBendPointBatchEditor(
            UmlClassDiagramViewModel viewModel,
            Function<String, Optional<ConnectorLayout>> visibleLayout) {
        this.viewModel = viewModel;
        this.visibleLayout = visibleLayout;
    }

    void materializeForEdit(String connectorId) {
        DiagramElementId id = DiagramElementId.of(connectorId);
        if (viewModel.layoutForConnector(id).isPresent()) return;
        visibleLayout.apply(connectorId).ifPresent(layout ->
                persist(Map.of(id, layout.withConnectorId(id)), Set.of(),
                        "Ruta UML preparada para edición manual."));
    }

    void moveOne(String connectorId, int index, double x, double y) {
        materializeForEdit(connectorId);
        ConnectorLayout layout = visibleLayout.apply(connectorId).orElse(null);
        if (layout == null || index < 0 || index >= layout.bendPoints().size()) return;
        var point = layout.bendPoints().get(index);
        ConnectorLayout moved = layout.withMovedBendPoint(index, x - point.x(), y - point.y());
        persist(Map.of(moved.connectorId(), moved), Set.of(), "Punto intermedio UML actualizado.");
    }

    Map<String, ConnectorLayout> snapshot(Set<SelectedBendPoint> selected) {
        Map<String, ConnectorLayout> layouts = new LinkedHashMap<>();
        for (String connectorId : group(selected).keySet()) {
            materializeForEdit(connectorId);
            visibleLayout.apply(connectorId).ifPresent(layout -> layouts.put(connectorId, layout));
        }
        return layouts;
    }

    void moveAll(Set<SelectedBendPoint> selected, Map<String, ConnectorLayout> snapshot,
                 double deltaX, double deltaY) {
        Map<String, List<Integer>> grouped = group(selected);
        Map<DiagramElementId, ConnectorLayout> updates = new LinkedHashMap<>();
        grouped.forEach((connectorId, indices) -> Optional.ofNullable(snapshot.get(connectorId)).ifPresent(layout -> {
            ConnectorLayout moved = layout;
            for (int index : indices) {
                if (index >= 0 && index < moved.bendPoints().size()) {
                    moved = moved.withMovedBendPoint(index, deltaX, deltaY);
                }
            }
            updates.put(moved.connectorId(), moved);
        }));
        persist(updates, Set.of(), "Puntos intermedios UML movidos con la selección.");
    }

    void removeAll(Set<SelectedBendPoint> selected) {
        Map<String, List<Integer>> grouped = group(selected);
        grouped.keySet().forEach(this::materializeForEdit);
        Map<DiagramElementId, ConnectorLayout> updates = new LinkedHashMap<>();
        java.util.Set<DiagramElementId> removals = new java.util.LinkedHashSet<>();
        grouped.forEach((connectorId, indices) -> visibleLayout.apply(connectorId).ifPresent(layout -> {
            ConnectorLayout reduced = layout;
            List<Integer> descending = new ArrayList<>(indices);
            descending.sort(Comparator.reverseOrder());
            for (int index : descending) {
                if (index >= 0 && index < reduced.bendPoints().size()) reduced = reduced.withoutBendPoint(index);
            }
            if (reduced.bendPoints().isEmpty() && generatedProjection(connectorId)) {
                removals.add(reduced.connectorId());
            } else {
                updates.put(reduced.connectorId(), reduced);
            }
        }));
        persist(updates, removals, "Puntos intermedios UML eliminados.");
    }

    private boolean generatedProjection(String connectorId) {
        String projectedId = rawIdAfterPrefix(connectorId, RELATION_PREFIX);
        return viewModel.projectedRelationById(projectedId)
                .map(relation -> !relation.usesOriginalConnectorLayout())
                .orElse(false);
    }

    private void persist(
            Map<DiagramElementId, ConnectorLayout> updates,
            Set<DiagramElementId> removals,
            String status) {
        if (updates.isEmpty() && removals.isEmpty()) return;
        viewModel.patchCurrentProject(project -> {
            DiagramLayout layout = project.layouts().activeLayout();
            for (DiagramElementId removal : removals) layout = layout.withoutConnector(removal);
            for (ConnectorLayout update : updates.values()) layout = layout.withConnector(update);
            return project.withLayouts(project.layouts().withLayout(layout));
        }, status);
    }

    private static Map<String, List<Integer>> group(Set<SelectedBendPoint> selected) {
        Map<String, List<Integer>> grouped = new LinkedHashMap<>();
        for (SelectedBendPoint point : selected == null ? Set.<SelectedBendPoint>of() : selected) {
            grouped.computeIfAbsent(point.connectorId(), ignored -> new ArrayList<>()).add(point.index());
        }
        return grouped;
    }
}
