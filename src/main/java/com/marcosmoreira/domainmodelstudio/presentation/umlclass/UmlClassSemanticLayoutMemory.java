package com.marcosmoreira.domainmodelstudio.presentation.umlclass;

import com.marcosmoreira.domainmodelstudio.application.visual.UmlClassSemanticZoomLevel;
import com.marcosmoreira.domainmodelstudio.application.visual.VisualElementLayoutIds;
import com.marcosmoreira.domainmodelstudio.domain.diagram.DiagramElementId;
import com.marcosmoreira.domainmodelstudio.domain.layout.NodeLayout;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassDiagramDocument;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlClassNode;
import com.marcosmoreira.domainmodelstudio.domain.umlclass.UmlModuleGroup;
import java.util.Collection;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.function.LongSupplier;

/**
 * Memoria efímera de geometría por nivel semántico para UML Clases.
 *
 * <p>La memoria no modifica el layout persistido del proyecto. Conserva objetivos
 * visuales por nivel, detecta cambios reales del layout base y permite interpolar
 * un cambio de representación sin ejecutar un layout global por cada frame.</p>
 */
final class UmlClassSemanticLayoutMemory {
    private static final long DEFAULT_TRANSITION_NANOS = 220_000_000L;
    private static final double EPSILON = 0.001;

    private final EnumMap<UmlClassSemanticZoomLevel, LinkedHashMap<DiagramElementId, NodeLayout>> layoutsByLevel =
            new EnumMap<>(UmlClassSemanticZoomLevel.class);
    private final Map<DiagramElementId, NodeLayout> observedBaseLayouts = new LinkedHashMap<>();
    private final EnumMap<UmlClassSemanticZoomLevel, LinkedHashMap<DiagramElementId, Boolean>> collapsedModulesByLevel =
            new EnumMap<>(UmlClassSemanticZoomLevel.class);
    private final LongSupplier nanoTime;
    private final long transitionDurationNanos;
    private Map<DiagramElementId, NodeLayout> transitionSource = Map.of();
    private UmlClassSemanticZoomLevel transitionFrom = UmlClassSemanticZoomLevel.DETAIL;
    private UmlClassSemanticZoomLevel transitionTo = UmlClassSemanticZoomLevel.DETAIL;
    private long transitionStartedAt;

    UmlClassSemanticLayoutMemory() {
        this(System::nanoTime, DEFAULT_TRANSITION_NANOS);
    }

    UmlClassSemanticLayoutMemory(LongSupplier nanoTime, long transitionDurationNanos) {
        this.nanoTime = nanoTime == null ? System::nanoTime : nanoTime;
        this.transitionDurationNanos = Math.max(1L, transitionDurationNanos);
        for (UmlClassSemanticZoomLevel level : UmlClassSemanticZoomLevel.values()) {
            layoutsByLevel.put(level, new LinkedHashMap<>());
            collapsedModulesByLevel.put(level, new LinkedHashMap<>());
        }
    }

    void beginTransition(UmlClassSemanticZoomLevel from, UmlClassSemanticZoomLevel to) {
        UmlClassSemanticZoomLevel safeFrom = safeLevel(from);
        UmlClassSemanticZoomLevel safeTo = safeLevel(to);
        if (safeFrom == safeTo) {
            return;
        }
        transitionFrom = safeFrom;
        transitionTo = safeTo;
        transitionSource = Map.copyOf(layoutsByLevel.get(safeFrom));
        transitionStartedAt = nanoTime.getAsLong();
    }

    NodeLayout moduleLayout(
            UmlModuleGroup module,
            NodeLayout baseLayout,
            boolean collapsed,
            UmlClassSemanticZoomLevel level
    ) {
        DiagramElementId elementId = VisualElementLayoutIds.umlModule(module.id());
        observeBaseLayout(elementId, baseLayout);
        UmlClassSemanticZoomLevel safeLevel = safeLevel(level);
        Boolean previousCollapsed = collapsedModulesByLevel.get(safeLevel).put(elementId, collapsed);
        if (previousCollapsed == null || previousCollapsed != collapsed) layoutsByLevel.get(safeLevel).remove(elementId);
        NodeLayout target = layoutsByLevel.get(safeLevel).computeIfAbsent(
                elementId, ignored -> moduleTarget(baseLayout, collapsed, safeLevel));
        return transitioned(elementId, target, null);
    }

    NodeLayout classLayout(
            UmlClassNode node,
            NodeLayout baseLayout,
            NodeLayout containingModuleLayout,
            UmlClassSemanticZoomLevel level
    ) {
        DiagramElementId elementId = VisualElementLayoutIds.umlClass(node.id());
        observeBaseLayout(elementId, baseLayout);
        UmlClassSemanticZoomLevel safeLevel = safeLevel(level);
        NodeLayout target = layoutsByLevel.get(safeLevel).computeIfAbsent(
                elementId,
                ignored -> classTarget(baseLayout, safeLevel));
        DiagramElementId moduleElementId = node.moduleId().isBlank()
                ? null
                : VisualElementLayoutIds.umlModule(node.moduleId());
        NodeLayout transitioned = transitioned(elementId, target, moduleElementId);
        if (!transitionActive() || transitionSource.containsKey(elementId) || moduleElementId == null) {
            return transitioned;
        }
        NodeLayout sourceModule = transitionSource.get(moduleElementId);
        NodeLayout anchor = sourceModule == null ? containingModuleLayout : sourceModule;
        return interpolate(anchorAtCenter(elementId, anchor, target), target, transitionProgress());
    }

    boolean transitionActive() {
        if (transitionFrom == transitionTo || transitionStartedAt <= 0L) {
            return false;
        }
        if (transitionProgress() >= 1.0) {
            finishTransition();
            return false;
        }
        return true;
    }

    void retainSemanticIds(Collection<UmlModuleGroup> modules, Collection<UmlClassNode> classes) {
        Set<DiagramElementId> retained = new LinkedHashSet<>();
        if (modules != null) {
            modules.stream().map(UmlModuleGroup::id).map(VisualElementLayoutIds::umlModule).forEach(retained::add);
        }
        if (classes != null) {
            classes.stream().map(UmlClassNode::id).map(VisualElementLayoutIds::umlClass).forEach(retained::add);
        }
        observedBaseLayouts.keySet().removeIf(id -> !retained.contains(id));
        layoutsByLevel.values().forEach(cache -> cache.keySet().removeIf(id -> !retained.contains(id)));
        collapsedModulesByLevel.values().forEach(cache -> cache.keySet().removeIf(id -> !retained.contains(id)));
        if (!transitionSource.isEmpty()) {
            LinkedHashMap<DiagramElementId, NodeLayout> pruned = new LinkedHashMap<>(transitionSource);
            pruned.keySet().removeIf(id -> !retained.contains(id));
            transitionSource = Map.copyOf(pruned);
        }
    }

    void invalidateElement(DiagramElementId elementId) {
        if (elementId == null) {
            return;
        }
        observedBaseLayouts.remove(elementId);
        layoutsByLevel.values().forEach(cache -> cache.remove(elementId));
        collapsedModulesByLevel.values().forEach(cache -> cache.remove(elementId));
    }

    void invalidateModule(String moduleId, UmlClassDiagramDocument document) {
        String normalized = moduleId == null ? "" : moduleId.strip();
        if (normalized.isBlank()) {
            return;
        }
        invalidateElement(VisualElementLayoutIds.umlModule(normalized));
        if (document != null) {
            document.classes().stream().filter(node -> node.moduleId().equals(normalized))
                    .map(UmlClassNode::id).map(VisualElementLayoutIds::umlClass).forEach(this::invalidateElement);
        }
    }

    void reset() {
        observedBaseLayouts.clear();
        layoutsByLevel.values().forEach(Map::clear);
        collapsedModulesByLevel.values().forEach(Map::clear);
        transitionSource = Map.of();
        transitionFrom = UmlClassSemanticZoomLevel.DETAIL;
        transitionTo = UmlClassSemanticZoomLevel.DETAIL;
        transitionStartedAt = 0L;
    }

    private NodeLayout transitioned(DiagramElementId elementId, NodeLayout target, DiagramElementId moduleElementId) {
        if (!transitionActive()) {
            return target;
        }
        NodeLayout source = transitionSource.get(elementId);
        if (source == null && moduleElementId != null) {
            source = transitionSource.get(moduleElementId);
        }
        if (source == null) {
            return target;
        }
        return interpolate(source, target, transitionProgress());
    }

    private void observeBaseLayout(DiagramElementId elementId, NodeLayout baseLayout) {
        NodeLayout previous = observedBaseLayouts.put(elementId, baseLayout);
        if (previous != null && geometryChanged(previous, baseLayout)) {
            layoutsByLevel.values().forEach(cache -> cache.remove(elementId));
        }
    }

    private static NodeLayout moduleTarget(
            NodeLayout baseLayout,
            boolean collapsed,
            UmlClassSemanticZoomLevel level
    ) {
        if (!collapsed) {
            return baseLayout;
        }
        double width = Math.max(210.0, Math.min(baseLayout.width(), 286.0));
        double heightLimit = level == UmlClassSemanticZoomLevel.OVERVIEW ? 108.0 : 118.0;
        double height = Math.max(88.0, Math.min(baseLayout.height(), heightLimit));
        double centerX = baseLayout.x() + baseLayout.width() / 2.0;
        double centerY = baseLayout.y() + baseLayout.height() / 2.0;
        return baseLayout.resizedTo(width, height).movedTo(centerX - width / 2.0, centerY - height / 2.0);
    }

    private static NodeLayout classTarget(NodeLayout baseLayout, UmlClassSemanticZoomLevel level) {
        if (level == UmlClassSemanticZoomLevel.DETAIL) {
            return baseLayout;
        }
        double width = Math.max(170.0, Math.min(baseLayout.width(), 238.0));
        double heightLimit = level == UmlClassSemanticZoomLevel.OVERVIEW ? 64.0 : 86.0;
        double height = Math.min(baseLayout.height(), heightLimit);
        double centerX = baseLayout.x() + baseLayout.width() / 2.0;
        double centerY = baseLayout.y() + baseLayout.height() / 2.0;
        return baseLayout.resizedTo(width, height).movedTo(centerX - width / 2.0, centerY - height / 2.0);
    }

    private static NodeLayout anchorAtCenter(DiagramElementId elementId, NodeLayout anchor, NodeLayout target) {
        if (anchor == null) {
            return target;
        }
        double width = Math.min(target.width(), Math.max(24.0, anchor.width() * 0.18));
        double height = Math.min(target.height(), Math.max(18.0, anchor.height() * 0.18));
        double centerX = anchor.x() + anchor.width() / 2.0;
        double centerY = anchor.y() + anchor.height() / 2.0;
        return new NodeLayout(
                elementId,
                com.marcosmoreira.domainmodelstudio.domain.layout.DiagramPoint.of(centerX - width / 2.0, centerY - height / 2.0),
                com.marcosmoreira.domainmodelstudio.domain.layout.DiagramSize.of(width, height),
                target.visible(), target.locked(), target.zOrder());
    }

    private double transitionProgress() {
        if (transitionStartedAt <= 0L) {
            return 1.0;
        }
        double elapsed = Math.max(0L, nanoTime.getAsLong() - transitionStartedAt);
        return Math.min(1.0, elapsed / transitionDurationNanos);
    }

    private void finishTransition() {
        transitionSource = Map.of();
        transitionFrom = transitionTo;
        transitionStartedAt = 0L;
    }

    private static NodeLayout interpolate(NodeLayout source, NodeLayout target, double progress) {
        double t = smoothStep(Math.max(0.0, Math.min(1.0, progress)));
        double x = lerp(source.x(), target.x(), t);
        double y = lerp(source.y(), target.y(), t);
        double width = lerp(source.width(), target.width(), t);
        double height = lerp(source.height(), target.height(), t);
        return target.resizedTo(width, height).movedTo(x, y);
    }

    private static double smoothStep(double value) {
        return value * value * (3.0 - 2.0 * value);
    }

    private static double lerp(double from, double to, double progress) {
        return from + (to - from) * progress;
    }

    private static boolean geometryChanged(NodeLayout left, NodeLayout right) {
        return Math.abs(left.x() - right.x()) > EPSILON
                || Math.abs(left.y() - right.y()) > EPSILON
                || Math.abs(left.width() - right.width()) > EPSILON
                || Math.abs(left.height() - right.height()) > EPSILON;
    }

    private static UmlClassSemanticZoomLevel safeLevel(UmlClassSemanticZoomLevel level) {
        return level == null ? UmlClassSemanticZoomLevel.DETAIL : level;
    }
}
