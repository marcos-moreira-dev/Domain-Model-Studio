package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorDiagramKind;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNode;
import com.marcosmoreira.domainmodelstudio.domain.behavior.BehaviorNodeKind;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.List;
import java.util.Objects;
import java.util.Comparator;

/** Contención visual mínima para el límite del sistema en UML Casos de uso. */
public final class UseCaseBoundaryLayoutSupport {

    private static final ContainerPadding BOUNDARY_PADDING = ContainerPadding.of(56.0, 84.0, 56.0, 56.0);
    private final ContainerAutoExpansionPolicy containerPolicy = new ContainerAutoExpansionPolicy();
    private final VisualLayoutService visualLayoutService = new VisualLayoutService();

    public DiagramProject moveNode(
            DiagramProject project,
            BehaviorDiagramKind diagramKind,
            List<BehaviorNode> nodes,
            String nodeId,
            double x,
            double y
    ) {
        Objects.requireNonNull(project, "project");
        if (diagramKind != BehaviorDiagramKind.UML_USE_CASE) {
            return visualLayoutService.moveNodeTo(project, VisualElementLayoutIds.behaviorNode(nodeId), x, y);
        }
        BehaviorNode movedNode = nodeById(nodeId, nodes);
        if (movedNode == null) {
            return visualLayoutService.moveNodeTo(project, VisualElementLayoutIds.behaviorNode(nodeId), x, y);
        }
        if (movedNode.kind() == BehaviorNodeKind.SYSTEM_BOUNDARY) {
            return moveBoundaryWithContainedUseCases(project, movedNode.id(), x, y, nodes);
        }
        BoundaryMembership membership = movedNode.kind() == BehaviorNodeKind.USE_CASE
                ? boundaryMembership(project, movedNode, nodes) : null;
        DiagramProject moved = visualLayoutService.moveNodeTo(project, VisualElementLayoutIds.behaviorNode(nodeId), x, y);
        return membership == null ? moved : fitBoundary(moved, membership);
    }

    private DiagramProject moveBoundaryWithContainedUseCases(
            DiagramProject project,
            String boundaryId,
            double x,
            double y,
            List<BehaviorNode> nodes
    ) {
        DiagramElementId boundaryLayoutId = VisualElementLayoutIds.behaviorNode(boundaryId);
        NodeLayout boundary = visualLayoutService.nodeLayout(project, boundaryLayoutId)
                .orElseThrow(() -> new IllegalArgumentException("No existe layout para el límite del sistema: " + boundaryId));
        double deltaX = x - boundary.x();
        double deltaY = y - boundary.y();
        List<DiagramElementId> containedUseCases = useCasesInsideBoundary(project, boundary, nodes);
        DiagramProject moved = visualLayoutService.moveNodeTo(project, boundaryLayoutId, x, y);
        return containerPolicy.moveNodesBy(moved, containedUseCases, deltaX, deltaY);
    }

    private DiagramProject fitBoundary(DiagramProject project, BoundaryMembership membership) {
        return containerPolicy.fitContainerToChildren(project, membership.boundaryId(), membership.useCaseIds(),
                BOUNDARY_PADDING, 420.0, 320.0);
    }

    private BoundaryMembership boundaryMembership(
            DiagramProject project, BehaviorNode movedUseCase, List<BehaviorNode> nodes) {
        NodeLayout movedLayout = visualLayoutService.nodeLayout(
                project, VisualElementLayoutIds.behaviorNode(movedUseCase.id())).orElse(null);
        if (movedLayout == null) return null;
        BehaviorNode boundary = nodes.stream()
                .filter(node -> node.kind() == BehaviorNodeKind.SYSTEM_BOUNDARY)
                .filter(node -> visualLayoutService.nodeLayout(project, VisualElementLayoutIds.behaviorNode(node.id()))
                        .filter(layout -> containerPolicy.centerInside(movedLayout, layout)).isPresent())
                .min(Comparator
                        .comparingInt((BehaviorNode node) -> sameOwner(node, movedUseCase) ? 0 : 1)
                        .thenComparingDouble(node -> boundaryArea(project, node))
                        .thenComparing(BehaviorNode::id))
                .orElse(null);
        if (boundary == null) return null;
        NodeLayout boundaryLayout = visualLayoutService.nodeLayout(
                project, VisualElementLayoutIds.behaviorNode(boundary.id())).orElseThrow();
        List<DiagramElementId> members = useCasesInsideBoundary(project, boundaryLayout, nodes);
        return new BoundaryMembership(VisualElementLayoutIds.behaviorNode(boundary.id()), members);
    }

    private double boundaryArea(DiagramProject project, BehaviorNode boundary) {
        return visualLayoutService.nodeLayout(project, VisualElementLayoutIds.behaviorNode(boundary.id()))
                .map(layout -> layout.width() * layout.height()).orElse(Double.POSITIVE_INFINITY);
    }

    private static boolean sameOwner(BehaviorNode boundary, BehaviorNode useCase) {
        return !boundary.owner().isBlank() && boundary.owner().equalsIgnoreCase(useCase.owner());
    }

    private List<DiagramElementId> useCasesInsideBoundary(DiagramProject project, NodeLayout boundary, List<BehaviorNode> nodes) {
        return nodes.stream()
                .filter(node -> node.kind() == BehaviorNodeKind.USE_CASE)
                .map(node -> visualLayoutService.nodeLayout(project, VisualElementLayoutIds.behaviorNode(node.id()))
                        .filter(layout -> containerPolicy.centerInside(layout, boundary))
                        .map(ignored -> VisualElementLayoutIds.behaviorNode(node.id())))
                .flatMap(java.util.Optional::stream)
                .toList();
    }

    private static BehaviorNode nodeById(String nodeId, List<BehaviorNode> nodes) {
        String normalized = normalize(nodeId);
        if (nodes == null || normalized.isBlank()) {
            return null;
        }
        return nodes.stream().filter(node -> node.id().equals(normalized)).findFirst().orElse(null);
    }

    private static String normalize(String value) {
        return value == null ? "" : value.strip();
    }

    private record BoundaryMembership(DiagramElementId boundaryId, List<DiagramElementId> useCaseIds) {
        private BoundaryMembership {
            useCaseIds = List.copyOf(useCaseIds);
        }
    }
}
