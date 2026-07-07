package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.export.UmlClassVisualExportSnapshot;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectedRelation;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectionEndpoint;
import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassProjectionEndpointKind;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.style.ElementStyle;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasBounds;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasStylePort;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.InteractiveCanvasAdapter;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.InteractiveCanvasConnector;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.InteractiveCanvasNode;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.InteractiveCanvasSelection;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;

/** Adaptador inmutable usado solo para rasterizar el snapshot 073. */
final class UmlClassSnapshotCanvasAdapter implements InteractiveCanvasAdapter, CanvasStylePort {
    private final UmlClassVisualExportSnapshot snapshot;

    UmlClassSnapshotCanvasAdapter(UmlClassVisualExportSnapshot snapshot) {
        this.snapshot = Objects.requireNonNull(snapshot, "snapshot");
    }

    @Override public DiagramTypeId diagramTypeId() { return DiagramTypeId.UML_CLASS; }

    @Override
    public List<InteractiveCanvasNode> nodes() {
        List<InteractiveCanvasNode> result = new ArrayList<>();
        snapshot.modules().forEach(module -> result.add(new InteractiveCanvasNode(
                VisualElementLayoutIds.umlModule(module.id()).value(),
                module.displayName(),
                firstNonBlank(module.path(), module.description()),
                "uml-module",
                true,
                false)));
        snapshot.classes().forEach(node -> result.add(new InteractiveCanvasNode(
                VisualElementLayoutIds.umlClass(node.id()).value(),
                node.displayName(),
                firstNonBlank(node.kind().displayName(), node.packageName(), node.responsibility()),
                "uml-class-" + node.kind().name().toLowerCase(Locale.ROOT).replace('_', '-'),
                true,
                false)));
        return List.copyOf(result);
    }

    @Override
    public List<InteractiveCanvasConnector> connectors() {
        return snapshot.relations().stream().map(relation -> new InteractiveCanvasConnector(
                VisualElementLayoutIds.umlRelation(relation.id()).value(),
                endpointLayoutId(relation.source()).value(),
                endpointLayoutId(relation.target()).value(),
                firstNonBlank(relation.label(), relation.kind().displayName()),
                "uml-relation-" + relation.kind().name().toLowerCase(Locale.ROOT).replace('_', '-'),
                true)).toList();
    }

    @Override public Optional<NodeLayout> layoutForNode(String elementId) {
        return snapshot.layout().nodeFor(DiagramElementId.of(elementId));
    }
    @Override public Optional<ConnectorLayout> layoutForConnector(String connectorId) {
        return snapshot.layout().connectorById(DiagramElementId.of(connectorId));
    }
    @Override public InteractiveCanvasSelection selection() { return InteractiveCanvasSelection.empty(); }
    @Override public void selectNode(String elementId, boolean additive) { }
    @Override public void selectConnector(String connectorId, boolean additive) { }
    @Override public void selectNodesInside(CanvasBounds selectionBounds, boolean additive) { }
    @Override public void clearSelection() { }
    @Override public void moveNode(String elementId, double x, double y) { }
    @Override public void moveSelectedNodesBy(double deltaX, double deltaY) { }
    @Override public void addBendPoint(String connectorId, double x, double y) { }
    @Override public void moveBendPoint(String connectorId, int index, double x, double y) { }
    @Override public void selectBendPoint(String connectorId, int index) { }
    @Override public void removeSelectedBendPoint() { }
    @Override public boolean supportsBendPoints() { return false; }
    @Override public void markDirty() { }

    @Override
    public Optional<ElementStyle> explicitStyleForElement(String elementId) {
        String normalized = elementId == null ? "" : elementId.strip();
        if (normalized.isBlank()) return Optional.empty();
        return snapshot.styleSheet().explicitStyleFor(DiagramElementId.of(normalized));
    }

    @Override
    public ElementStyle resolvedStyleForElement(String elementId) {
        String normalized = elementId == null ? "" : elementId.strip();
        return normalized.isBlank()
                ? snapshot.styleSheet().defaultStyle()
                : snapshot.styleSheet().resolvedStyleFor(DiagramElementId.of(normalized));
    }

    @Override public void applyElementStyle(String elementId, ElementStyle style) { }
    @Override public void resetElementStyle(String elementId) { }

    private static DiagramElementId endpointLayoutId(UmlClassProjectionEndpoint endpoint) {
        return endpoint.kind() == UmlClassProjectionEndpointKind.MODULE
                ? VisualElementLayoutIds.umlModule(endpoint.id())
                : VisualElementLayoutIds.umlClass(endpoint.id());
    }

    private static String firstNonBlank(String... values) {
        for (String value : values) {
            String normalized = value == null ? "" : value.strip();
            if (!normalized.isBlank()) return normalized;
        }
        return "";
    }
}
