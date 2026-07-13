package com.marcosmoreira.domainmodelstudio.application.visual;

import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.DiagramLayout;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import java.util.List;

/** Evita que un arrastre accidental convierta un módulo UML en un lienzo gigantesco. */
final class UmlClassContainerExpansionGuard {
    private static final double MINIMUM_SPAN_LIMIT = 2_400.0;
    private static final double SPAN_PER_CLUSTER_COLUMN = 900.0;

    boolean permits(DiagramLayout layout, List<DiagramElementId> childIds) {
        if (layout == null || childIds == null || childIds.isEmpty()) return true;
        List<NodeLayout> children = childIds.stream()
                .map(layout::nodeFor)
                .flatMap(java.util.Optional::stream)
                .filter(NodeLayout::visible)
                .toList();
        if (children.size() < 2) return true;
        double minX = children.stream().mapToDouble(NodeLayout::x).min().orElse(0.0);
        double minY = children.stream().mapToDouble(NodeLayout::y).min().orElse(0.0);
        double maxX = children.stream().mapToDouble(node -> node.x() + node.width()).max().orElse(0.0);
        double maxY = children.stream().mapToDouble(node -> node.y() + node.height()).max().orElse(0.0);
        double limit = Math.max(MINIMUM_SPAN_LIMIT,
                Math.ceil(Math.sqrt(children.size())) * SPAN_PER_CLUSTER_COLUMN);
        return finite(minX, minY, maxX, maxY) && maxX - minX <= limit && maxY - minY <= limit;
    }

    private static boolean finite(double... values) {
        for (double value : values) if (!Double.isFinite(value)) return false;
        return true;
    }
}
