package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import java.util.Objects;
import javafx.scene.Node;

/** Metadatos estables para resolver gestos sin inferir semántica desde CSS. */
public final class CanvasInteractionTargetMetadata {
    private static final String KEY = "dms.canvas.interaction-target";

    private CanvasInteractionTargetMetadata() { }

    public static <T extends Node> T mark(T node, CanvasInteractionTargetKind kind) {
        Objects.requireNonNull(node, "node");
        node.getProperties().put(KEY, kind == null ? CanvasInteractionTargetKind.UNKNOWN : kind);
        return node;
    }

    public static CanvasInteractionTargetKind resolve(Object target, Node traversalBoundary) {
        if (!(target instanceof Node node)) return CanvasInteractionTargetKind.UNKNOWN;
        Node current = node;
        while (current != null && current != traversalBoundary) {
            Object value = current.getProperties().get(KEY);
            if (value instanceof CanvasInteractionTargetKind kind) return kind;
            current = current.getParent();
        }
        return CanvasInteractionTargetKind.UNKNOWN;
    }
}
