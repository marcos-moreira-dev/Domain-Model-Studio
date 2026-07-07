package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.domain.layout.ConnectorLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class VisualCommentCanvasAdapterSequenceDelegationTest {

    @Test
    void visualCommentDecoratorKeepsConnectorMovePort() {
        InteractiveCanvasAdapter delegate = new MovableDelegate();
        VisualCommentCanvasAdapter adapter = new VisualCommentCanvasAdapter(delegate);

        assertTrue(adapter instanceof CanvasConnectorMovePort);
        assertTrue(adapter.supportsConnectorMove("behavior-edge:relacion_1"));
    }

    private static final class MovableDelegate implements InteractiveCanvasAdapter, CanvasProjectStylePort, CanvasConnectorMovePort {
        @Override public DiagramTypeId diagramTypeId() { return DiagramTypeId.UML_SEQUENCE; }
        @Override public List<InteractiveCanvasNode> nodes() { return List.of(); }
        @Override public List<InteractiveCanvasConnector> connectors() { return List.of(); }
        @Override public Optional<NodeLayout> layoutForNode(String elementId) { return Optional.empty(); }
        @Override public Optional<ConnectorLayout> layoutForConnector(String connectorId) { return Optional.empty(); }
        @Override public InteractiveCanvasSelection selection() { return InteractiveCanvasSelection.empty(); }
        @Override public boolean supportsBendPoints() { return false; }
        @Override public void addBendPoint(String connectorId, double x, double y) {}
        @Override public void moveBendPoint(String connectorId, int index, double x, double y) {}
        @Override public void selectBendPoint(String connectorId, int index) {}
        @Override public void removeSelectedBendPoint() {}
        @Override public void selectNode(String elementId, boolean additive) {}
        @Override public void selectConnector(String connectorId, boolean additive) {}
        @Override public void selectNodesInside(CanvasBounds selectionBounds, boolean additive) {}
        @Override public void clearSelection() {}
        @Override public void moveNode(String elementId, double x, double y) {}
        @Override public void moveSelectedNodesBy(double deltaX, double deltaY) {}
        @Override public void moveSelectedConnectorBendPointsBy(double deltaX, double deltaY) {}
        @Override public void markDirty() {}
        @Override public com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject currentStyleProject() { return null; }
        @Override public void patchStyleProject(java.util.function.UnaryOperator<com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject> patch, String statusMessage) {}
        @Override public boolean supportsConnectorMove(String connectorId) { return true; }
        @Override public void moveConnectorBy(String connectorId, double deltaX, double deltaY) {}
    }
}
