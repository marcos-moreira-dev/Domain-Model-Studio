package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramProject;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;

/** Detecta layouts especializados materializados sin reconstruir su especificación. */
final class SpecializedVisualLayoutCompletenessPolicy {

    boolean graphLayoutAlreadyComplete(DiagramProject project) {
        DiagramLayout layout = project.layouts().activeLayout();
        if (project.logicalBusinessGraphDocument().isPresent()) {
            var document = project.logicalBusinessGraphDocument().orElseThrow();
            return document.nodes().stream().allMatch(node -> layout.nodeFor(
                    VisualElementLayoutIds.logicalBusinessGraphNode(node.code())).isPresent())
                    && document.edges().stream().allMatch(edge -> layout.connectorById(
                    VisualElementLayoutIds.logicalBusinessGraphEdge(edge.id())).isPresent());
        }
        if (project.freeGraph().isPresent()) {
            var document = project.freeGraph().orElseThrow();
            return document.nodes().stream().allMatch(node -> layout.nodeFor(
                    VisualElementLayoutIds.freeGraphNode(node.id())).isPresent())
                    && document.edges().stream().allMatch(edge -> layout.connectorById(
                    VisualElementLayoutIds.freeGraphEdge(edge.id())).isPresent());
        }
        return false;
    }

    boolean otherSpecializedLayoutAlreadyComplete(DiagramProject project) {
        DiagramLayout layout = project.layouts().activeLayout();
        if (project.moduleMap().isPresent()) return moduleMapComplete(project, layout);
        if (project.screenFlow().isPresent()) {
            var document = project.screenFlow().orElseThrow();
            return document.screens().stream().allMatch(screen -> layout.nodeFor(VisualElementLayoutIds.screen(screen.id())).isPresent())
                    && document.transitions().stream().allMatch(item -> layout.connectorById(VisualElementLayoutIds.transition(item.id())).isPresent());
        }
        if (project.wireframe().isPresent()) {
            var document = project.wireframe().orElseThrow();
            return document.screens().stream().allMatch(screen -> layout.nodeFor(VisualElementLayoutIds.wireframeScreen(screen.id())).isPresent())
                    && document.components().stream().allMatch(item -> layout.nodeFor(VisualElementLayoutIds.wireframeComponent(item.id())).isPresent());
        }
        if (project.behaviorDiagram().isPresent()) {
            var document = project.behaviorDiagram().orElseThrow();
            return document.nodes().stream().allMatch(node -> layout.nodeFor(VisualElementLayoutIds.behaviorNode(node.id())).isPresent())
                    && document.edges().stream().allMatch(edge -> layout.connectorById(VisualElementLayoutIds.behaviorEdge(edge.id())).isPresent());
        }
        if (project.architectureDiagram().isPresent()) {
            var document = project.architectureDiagram().orElseThrow();
            return document.nodes().stream().allMatch(node -> layout.nodeFor(VisualElementLayoutIds.architectureNode(node.id())).isPresent())
                    && document.edges().stream().allMatch(edge -> layout.connectorById(VisualElementLayoutIds.architectureEdge(edge.id())).isPresent());
        }
        if (project.rolesPermissions().isPresent()) {
            var document = project.rolesPermissions().orElseThrow();
            return document.roles().stream().allMatch(role -> layout.nodeFor(VisualElementLayoutIds.role(role.id())).isPresent())
                    && document.permissions().stream().allMatch(item -> layout.nodeFor(VisualElementLayoutIds.permission(item.id())).isPresent())
                    && document.assignments().stream().allMatch(item -> layout.connectorById(VisualElementLayoutIds.assignment(item.id())).isPresent());
        }
        return false;
    }

    private boolean moduleMapComplete(DiagramProject project, DiagramLayout layout) {
        var document = project.moduleMap().orElseThrow();
        return document.modules().stream().allMatch(module -> layout.nodeFor(VisualElementLayoutIds.module(module.id())).isPresent())
                && document.modules().stream().filter(module -> !module.parentId().isBlank()).allMatch(module ->
                layout.connectorById(VisualElementLayoutIds.moduleContainment(module.parentId(), module.id())).isPresent())
                && document.dependencies().stream().allMatch(item -> layout.connectorById(VisualElementLayoutIds.dependency(item.id())).isPresent());
    }
}
