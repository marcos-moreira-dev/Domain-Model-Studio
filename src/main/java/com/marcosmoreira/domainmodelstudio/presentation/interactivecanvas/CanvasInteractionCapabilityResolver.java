package com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas;

import com.marcosmoreira.domainmodelstudio.domain.catalog.DiagramTypeId;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.CanvasInteractionCapabilities.*;
import com.marcosmoreira.domainmodelstudio.presentation.interactivecanvas.profile.DiagramInteractionProfile;
import java.util.Objects;

/** Resuelve capacidades reales sin confundir los puertos anunciados por un decorador. */
public final class CanvasInteractionCapabilityResolver {
    private CanvasInteractionCapabilityResolver() { }

    public static CanvasInteractionCapabilities resolve(
            InteractiveCanvasAdapter decoratedAdapter, DiagramInteractionProfile profile) {
        Objects.requireNonNull(decoratedAdapter, "decoratedAdapter");
        Objects.requireNonNull(profile, "profile");
        InteractiveCanvasAdapter actual = unwrap(decoratedAdapter);
        NodeDragMode dragMode = nodeDragMode(actual.diagramTypeId(), profile);
        boolean realLivePreview = actual instanceof CanvasLivePreviewPort port
                && profile.supportsLivePreview() && port.supportsLivePreview();
        PreviewMode preview = !profile.supportsNodeDragging() ? PreviewMode.NONE
                : realLivePreview ? PreviewMode.LIVE : PreviewMode.GHOST;
        // El modelo se confirma una sola vez en release. Esto evita que contenedores
        // autoajustables cambien el sistema de coordenadas en mitad del gesto.
        CommitMode commit = CommitMode.ON_RELEASE;
        boolean directLines = actual instanceof CanvasConnectorHitTestPort hitTestPort
                && hitTestPort.connectorLineHitTestingEnabled();
        return new CanvasInteractionCapabilities(
                dragMode,
                preview,
                commit,
                directLines ? ConnectorPickMode.DIRECT_LINE : ConnectorPickMode.GEOMETRIC_BACKGROUND,
                actual instanceof CanvasConnectorMovePort);
    }

    public static InteractiveCanvasAdapter unwrap(InteractiveCanvasAdapter adapter) {
        InteractiveCanvasAdapter current = Objects.requireNonNull(adapter, "adapter");
        while (current instanceof VisualCommentCanvasAdapter comments) current = comments.delegate();
        return current;
    }

    private static NodeDragMode nodeDragMode(DiagramTypeId type, DiagramInteractionProfile profile) {
        if (!profile.supportsNodeDragging()) return NodeDragMode.NONE;
        if (DiagramTypeId.UML_SEQUENCE.equals(type)) return NodeDragMode.HORIZONTAL_ONLY;
        return NodeDragMode.FREE;
    }
}
